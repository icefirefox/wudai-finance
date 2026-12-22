package com.wudaifinance.message.entity;

import com.wudaifinance.message.api.MessageKind;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Message {
    /** NONE 未要求发邮件；SKIPPED 要求了但邮箱未验证或邮件服务未配置。 */
    public enum EmailStatus { NONE, SKIPPED, PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Enumerated(EnumType.STRING)
    private MessageKind kind;
    private String title;
    private String body;
    private boolean inInbox = true;
    private Instant readAt;
    @Enumerated(EnumType.STRING)
    private EmailStatus emailStatus = EmailStatus.NONE;
    private int emailAttempts;
    private Instant emailNextAttempt;
    private String emailError;
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public MessageKind getKind() {
        return kind;
    }

    public void setKind(MessageKind kind) {
        this.kind = kind;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public boolean isInInbox() {
        return inInbox;
    }

    public void setInInbox(boolean inInbox) {
        this.inInbox = inInbox;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public void setReadAt(Instant readAt) {
        this.readAt = readAt;
    }

    public EmailStatus getEmailStatus() {
        return emailStatus;
    }

    public void setEmailStatus(EmailStatus emailStatus) {
        this.emailStatus = emailStatus;
    }

    public int getEmailAttempts() {
        return emailAttempts;
    }

    public void setEmailAttempts(int emailAttempts) {
        this.emailAttempts = emailAttempts;
    }

    public Instant getEmailNextAttempt() {
        return emailNextAttempt;
    }

    public void setEmailNextAttempt(Instant emailNextAttempt) {
        this.emailNextAttempt = emailNextAttempt;
    }

    public String getEmailError() {
        return emailError;
    }

    public void setEmailError(String emailError) {
        this.emailError = emailError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
