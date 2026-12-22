package com.wudaifinance.dto;

import com.wudaifinance.entity.Question;

import java.time.Instant;

public record QuestionResponse(Long id, String content, String instrument, Question.Status status, String answer,
                               Instant createdAt, Instant answeredAt) {
}
