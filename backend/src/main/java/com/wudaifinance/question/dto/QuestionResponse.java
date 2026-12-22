package com.wudaifinance.question.dto;

import com.wudaifinance.question.model.QuestionStatus;
import java.time.Instant;

public record QuestionResponse(Long id, String content, String instrument, QuestionStatus status, String answer,
                               Instant createdAt, Instant answeredAt) {
}
