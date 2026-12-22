package com.wudaifinance.message.service;

import com.wudaifinance.account.api.Account;
import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.common.config.AppProperties;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.mail.api.Mailer;
import com.wudaifinance.message.api.MessageKind;
import com.wudaifinance.message.entity.Message;
import com.wudaifinance.message.repository.MessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** 后台发送已登记的邮件，失败会重试；极端情况下可能重复发送，但不会丢失。 */
@Service
public class EmailDispatcher {
    private static final Logger log = LoggerFactory.getLogger(EmailDispatcher.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LEASE = Duration.ofMinutes(5);

    private final MessageRepository messages;
    private final Accounts accounts;
    private final Mailer mailer;
    private final JdbcClient jdbc;
    private final AppProperties props;
    private final TransactionTemplate tx;

    public EmailDispatcher(MessageRepository messages, Accounts accounts, Mailer mailer, JdbcClient jdbc,
                           AppProperties props, TransactionTemplate tx) {
        this.messages = messages;
        this.accounts = accounts;
        this.mailer = mailer;
        this.jdbc = jdbc;
        this.props = props;
        this.tx = tx;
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
                Account u = accounts.get(m.getUserId());
                boolean broadcast = m.getKind() == MessageKind.BROADCAST;
                if (broadcast && !u.digestOptIn()) {
                    status = Message.EmailStatus.SKIPPED;
                } else {
                    mailer.send(u.email(), m.getTitle(), m.getBody(),
                            broadcast ? props.publicUrl() + "/#/unsubscribe?token=" + u.unsubscribeToken() : null);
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
