package com.wudaifinance.dto;

import com.wudaifinance.entity.Message;

import java.time.Instant;

public record MessageResponse(Long id, Message.Kind kind, String title, String body, boolean read,
                              Message.EmailStatus emailStatus, Instant createdAt) {

    public static MessageResponse from(Message m) {
        return new MessageResponse(m.getId(), m.getKind(), m.getTitle(), m.getBody(), m.getReadAt() != null, m.getEmailStatus(), m.getCreatedAt());
    }
}
