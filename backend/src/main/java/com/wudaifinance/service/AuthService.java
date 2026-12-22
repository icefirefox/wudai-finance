package com.wudaifinance.service;

import com.wudaifinance.client.mail.Mailer;
import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.dto.LoginRequest;
import com.wudaifinance.dto.RegisterRequest;
import com.wudaifinance.dto.TokenResponse;
import com.wudaifinance.dto.UpdateProfileRequest;
import com.wudaifinance.dto.UserResponse;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.exception.ConflictException;
import com.wudaifinance.exception.InvalidCredentialsException;
import com.wudaifinance.exception.InvalidRequestException;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.MessageRepository;
import com.wudaifinance.repository.ReminderTaskRepository;
import com.wudaifinance.repository.RoleRepository;
import com.wudaifinance.security.Roles;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final ReminderTaskRepository tasks;
    private final MessageRepository messages;
    private final PasswordEncoder encoder;
    private final JwtTokenService tokens;
    private final CurrentUserService currentUser;
    private final RateLimiter limiter;
    private final Mailer mailer;
    private final JdbcClient jdbc;
    private final AppProperties props;
    private final TransactionTemplate tx;
    /** 用户不存在时也做一次比对，避免响应时间暴露邮箱是否注册。 */
    private final String dummyHash;

    public AuthService(AppUserRepository users, RoleRepository roles, ReminderTaskRepository tasks, MessageRepository messages,
                       PasswordEncoder encoder, JwtTokenService tokens, CurrentUserService currentUser, RateLimiter limiter,
                       Mailer mailer, JdbcClient jdbc, AppProperties props, TransactionTemplate tx) {
        this.users = users;
        this.roles = roles;
        this.tasks = tasks;
        this.messages = messages;
        this.encoder = encoder;
        this.tokens = tokens;
        this.currentUser = currentUser;
        this.limiter = limiter;
        this.mailer = mailer;
        this.jdbc = jdbc;
        this.props = props;
        this.tx = tx;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String validZone(String zone) {
        try {
            return ZoneId.of(zone).getId();
        } catch (RuntimeException e) {
            throw new InvalidRequestException("时区不正确");
        }
    }

    /** 注册后一律为 USER 角色，任何人都不能自行注册成管理员。 */
    public void register(RegisterRequest request, String clientIp) {
        limiter.check("register:" + clientIp, 20, Duration.ofHours(1));
        AppUser user = new AppUser();
        user.setEmail(normalizeEmail(request.email()));
        user.setPasswordHash(encoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setTimeZone(validZone(request.timeZone()));
        user.setUnsubscribeToken(Texts.randomToken());
        try {
            tx.executeWithoutResult(s -> {
                if (users.existsByEmail(user.getEmail())) {
                    throw new ConflictException("该邮箱已注册");
                }
                user.getRoles().add(roles.findByCode(Roles.USER).orElseThrow());
                users.saveAndFlush(user);
            });
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("该邮箱已注册");
        }
        if (mailer.enabled()) {
            try {
                sendVerification(user);
            } catch (RuntimeException e) {
                // 账号已建好，用户可以登录后重新发送
                log.warn("用户 {} 的验证邮件发送失败：{}", user.getId(), Texts.errorOf(e));
            }
        }
    }

    public TokenResponse login(LoginRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        limiter.check("login-ip:" + clientIp, 60, Duration.ofMinutes(15));
        limiter.check("login:" + email, 10, Duration.ofMinutes(15));
        AppUser user = users.findByEmail(email).orElse(null);
        boolean matches = encoder.matches(request.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matches || !user.isEnabled()) {
            throw new InvalidCredentialsException();
        }
        return tokens.issueAccessToken(user);
    }

    public UserResponse me() {
        return view(currentUser.currentUser());
    }

    public UserResponse updateProfile(UpdateProfileRequest request) {
        String zone = validZone(request.timeZone());
        tx.executeWithoutResult(s -> {
            AppUser user = users.findById(currentUser.currentUserId()).orElseThrow();
            user.setDisplayName(request.displayName().trim());
            user.setTimeZone(zone);
            user.setDigestOptIn(request.digestOptIn());
        });
        return me();
    }

    public void resendVerification() {
        AppUser user = currentUser.currentUser();
        if (user.isEmailVerified()) {
            throw new InvalidRequestException("邮箱已验证");
        }
        if (!mailer.enabled()) {
            throw new InvalidRequestException("系统尚未配置邮件服务");
        }
        limiter.check("verify:" + user.getId(), 3, Duration.ofHours(1));
        sendVerification(user);
    }

    private void sendVerification(AppUser user) {
        String token = Texts.randomToken();
        tx.executeWithoutResult(s -> {
            jdbc.sql("delete from email_token where user_id = ? or expires_at < now()").param(user.getId()).update();
            jdbc.sql("insert into email_token (token_hash, user_id, expires_at) values (?, ?, ?)")
                    .params(Texts.sha256(token), user.getId(), Timestamp.from(Instant.now().plus(Duration.ofHours(24)))).update();
        });
        mailer.send(user.getEmail(), "请验证你的邮箱", "点击下面的链接完成邮箱验证，24 小时内有效：\n\n"
                + props.publicUrl() + "/#/verify?token=" + token + "\n\n如果不是你本人注册，请忽略这封邮件。", null);
    }

    public void verify(String token) {
        tx.executeWithoutResult(s -> {
            Long userId = jdbc.sql("delete from email_token where token_hash = ? and expires_at > now() returning user_id")
                    .param(Texts.sha256(token)).query(Long.class).optional()
                    .orElseThrow(() -> new InvalidRequestException("验证链接无效或已过期，请登录后重新发送"));
            users.findById(userId).orElseThrow().setEmailVerified(true);
        });
    }

    public void unsubscribe(String token) {
        tx.executeWithoutResult(s -> users.findByUnsubscribeToken(token)
                .orElseThrow(() -> new InvalidRequestException("退订链接无效")).setDigestOptIn(false));
    }

    private UserResponse view(AppUser user) {
        return UserResponse.from(user, props.quota(), tasks.countByUserId(user.getId()),
                messages.countByUserIdAndInInboxTrueAndReadAtIsNull(user.getId()));
    }
}
