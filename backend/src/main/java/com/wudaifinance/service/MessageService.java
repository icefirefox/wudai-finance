package com.wudaifinance.service;

import com.wudaifinance.client.mail.Mailer;
import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.dto.MessageResponse;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.entity.Message;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.MessageRepository;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** 站内消息与邮件的统一出口。邮件先写库再由后台发送，失败会重试；极端情况下可能重复发送，但不会丢失。 */
@Service
public class MessageService {
    private static final Logger log = LoggerFactory.getLogger(MessageService.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LEASE = Duration.ofMinutes(5);

    private final MessageRepository messages;
    private final CurrentUserService currentUser;
    private final AppUserRepository users;
    private final Mailer mailer;
    private final JdbcClient jdbc;
    private final AppProperties props;
    private final TransactionTemplate tx;

    public MessageService(MessageRepository messages, CurrentUserService currentUser, AppUserRepository users,
                          Mailer mailer, JdbcClient jdbc, AppProperties props, TransactionTemplate tx) {
        this.messages = messages;
        this.currentUser = currentUser;
        this.users = users;
        this.mailer = mailer;
        this.jdbc = jdbc;
        this.props = props;
        this.tx = tx;
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> listMine(Pageable page) {
        return messages.findByUserIdAndInInboxTrueOrderByIdDesc(currentUser.currentUserId(), page).map(MessageResponse::from);
    }

    public void markRead(Long id) {
        messages.markRead(currentUser.currentUserId(), id, Instant.now());
    }

    public void markAllRead() {
        messages.markAllRead(currentUser.currentUserId(), Instant.now());
    }

    public Message deliver(AppUser user, Message.Kind kind, String title, String body, boolean inbox, boolean email) {
        Message m = new Message();
        m.setUserId(user.getId());
        m.setKind(kind);
        m.setTitle(Texts.truncate(title, 200));
        m.setBody(body);
        if (email && mailer.enabled() && user.isEmailVerified()) {
            m.setEmailStatus(Message.EmailStatus.PENDING);
            m.setEmailNextAttempt(Instant.now());
        } else if (email) {
            m.setEmailStatus(Message.EmailStatus.SKIPPED);
        }
        // 只选了邮件但发不出去时，仍放进站内，避免提醒凭空消失
        m.setInInbox(inbox || m.getEmailStatus() == Message.EmailStatus.SKIPPED);
        return messages.save(m);
    }

    /** 群发：所有目标用户都有站内消息，邮件只发给已验证且主动订阅的用户。 */
    public int broadcast(String title, String body, boolean proOnly, boolean email) {
        return jdbc.sql("""
                insert into message (user_id, kind, title, body, email_status, email_next_attempt)
                select id, 'BROADCAST', :title, :body,
                       case when :email and email_verified and digest_opt_in then 'PENDING' else 'NONE' end, now()
                from app_user
                where not :proOnly or (plan = 'PRO' and (plan_expires_at is null or plan_expires_at > now()))""")
                .param("title", title).param("body", body).param("email", email && mailer.enabled())
                .param("proOnly", proOnly).update();
    }

    @Scheduled(fixedDelayString = "PT10S", initialDelayString = "PT15S")
    public void sendPending() {
        if (!mailer.enabled()) return;
        List<Message> batch = tx.execute(s -> {
            List<Message> claimed = messages.claimEmails();
            claimed.forEach(m -> {
                m.setEmailAttempts(m.getEmailAttempts() + 1);
                m.setEmailNextAttempt(Instant.now().plus(LEASE));
            });
            return claimed;
        });
        for (Message m : batch) {
            Message.EmailStatus status = Message.EmailStatus.SENT;
            String error = null;
            try {
                AppUser u = users.findById(m.getUserId()).orElseThrow();
                boolean broadcast = m.getKind() == Message.Kind.BROADCAST;
                if (broadcast && !u.isDigestOptIn()) {
                    status = Message.EmailStatus.SKIPPED;
                } else {
                    mailer.send(u.getEmail(), m.getTitle(), m.getBody(),
                            broadcast ? props.publicUrl() + "/#/unsubscribe?token=" + u.getUnsubscribeToken() : null);
                }
            } catch (RuntimeException e) {
                log.warn("消息 {} 邮件发送失败：{}", m.getId(), Texts.errorOf(e));
                status = m.getEmailAttempts() >= MAX_ATTEMPTS ? Message.EmailStatus.FAILED : Message.EmailStatus.PENDING;
                error = Texts.errorOf(e);
            }
            // 只更新邮件字段，避免覆盖用户同时标记的已读状态
            jdbc.sql("update message set email_status = ?, email_error = ? where id = ?").params(status.name(), error, m.getId()).update();
        }
    }
}
