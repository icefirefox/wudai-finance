package com.wudaifinance.account.service;

import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.dto.LoginRequest;
import com.wudaifinance.account.dto.RegisterRequest;
import com.wudaifinance.account.dto.TokenResponse;
import com.wudaifinance.account.dto.UpdateProfileRequest;
import com.wudaifinance.account.dto.UserResponse;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.model.MenuArea;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.account.repository.RoleRepository;
import com.wudaifinance.account.security.Roles;
import com.wudaifinance.account.security.UserAuthorities;
import com.wudaifinance.common.config.AppProperties;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidCredentialsException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.util.RateLimiter;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.common.util.TimeZones;
import com.wudaifinance.mail.api.Mailer;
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
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final JwtTokenService tokens;
    private final CurrentUserService currentUser;
    private final RateLimiter limiter;
    private final Mailer mailer;
    private final JdbcClient jdbc;
    private final AppProperties props;
    private final PlanQuota quota;
    private final MenuService menus;
    private final TransactionTemplate tx;
    /** 用户不存在时也做一次比对，避免响应时间暴露邮箱是否注册。 */
    private final String dummyHash;

    public AuthService(AppUserRepository users, RoleRepository roles,
                       PasswordEncoder encoder, JwtTokenService tokens, CurrentUserService currentUser, RateLimiter limiter,
                       Mailer mailer, JdbcClient jdbc, AppProperties props, PlanQuota quota, MenuService menus, TransactionTemplate tx) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.tokens = tokens;
        this.currentUser = currentUser;
        this.limiter = limiter;
        this.mailer = mailer;
        this.jdbc = jdbc;
        this.props = props;
        this.quota = quota;
        this.menus = menus;
        this.tx = tx;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** 注册后一律为 USER 角色，任何人都不能自行注册成管理员。 */
    public void register(RegisterRequest request, String clientIp) {
        limiter.check("register:" + clientIp, 20, Duration.ofHours(1));
        AppUser user = new AppUser();
        user.setEmail(normalizeEmail(request.email()));
        user.setPasswordHash(encoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setTimeZone(TimeZones.requireValid(request.timeZone()));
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
        String zone = TimeZones.requireValid(request.timeZone());
        tx.executeWithoutResult(s -> {
            AppUser user = users.findById(currentUser.id()).orElseThrow();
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
        List<String> held = UserAuthorities.permissionCodes(user);
        return UserResponse.from(user, quota, menus.visibleTo(held, MenuArea.SITE), menus.visibleTo(held, MenuArea.ADMIN));
    }
}
