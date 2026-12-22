package com.wudaifinance.message.service;

import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.mail.api.Mailer;
import com.wudaifinance.message.api.MessageKind;
import com.wudaifinance.message.api.MessageSender;
import com.wudaifinance.message.dto.MessageResponse;
import com.wudaifinance.message.entity.Message;
import com.wudaifinance.message.repository.MessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** 邮件只在这里登记，由 EmailDispatcher 在后台发送。 */
@Service
public class MessageService implements MessageSender {
    private final MessageRepository messages;
    private final CurrentUser currentUser;
    private final Accounts accounts;
    private final Mailer mailer;
    private final JdbcTemplate jdbc;

    public MessageService(MessageRepository messages, CurrentUser currentUser, Accounts accounts, Mailer mailer, JdbcTemplate jdbc) {
        this.messages = messages;
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.mailer = mailer;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> listMine(Pageable page) {
        return messages.findByUserIdAndInInboxTrueOrderByIdDesc(currentUser.id(), page).map(MessageResponse::from);
    }

    public void markRead(Long id) {
        messages.markRead(currentUser.id(), id, Instant.now());
    }

    public void markAllRead() {
        messages.markAllRead(currentUser.id(), Instant.now());
    }

    public long unreadCount() {
        return messages.countByUserIdAndInInboxTrueAndReadAtIsNull(currentUser.id());
    }

    @Override
    public void deliver(Long userId, MessageKind kind, String title, String body, boolean inbox, boolean email) {
        Message m = new Message();
        m.setUserId(userId);
        m.setKind(kind);
        m.setTitle(Texts.truncate(title, 200));
        m.setBody(body);
        if (email && mailer.enabled() && accounts.get(userId).emailVerified()) {
            m.setEmailStatus(Message.EmailStatus.PENDING);
            m.setEmailNextAttempt(Instant.now());
        } else if (email) {
            m.setEmailStatus(Message.EmailStatus.SKIPPED);
        }
        // 只选了邮件但发不出去时，仍放进站内，避免提醒凭空消失
        m.setInInbox(inbox || m.getEmailStatus() == Message.EmailStatus.SKIPPED);
        messages.save(m);
    }

    @Override
    @Transactional
    public int broadcast(String title, String body, boolean proOnly, boolean email) {
        List<Accounts.BroadcastTarget> targets = accounts.broadcastTargets(proOnly);
        boolean sendEmail = email && mailer.enabled();
        jdbc.batchUpdate("insert into message (user_id, kind, title, body, email_status, email_next_attempt) values (?, 'BROADCAST', ?, ?, ?, now())",
                targets, 500, (ps, t) -> {
                    ps.setLong(1, t.userId());
                    ps.setString(2, title);
                    ps.setString(3, body);
                    ps.setString(4, (sendEmail && t.acceptsEmail() ? Message.EmailStatus.PENDING : Message.EmailStatus.NONE).name());
                });
        return targets.size();
    }
}
