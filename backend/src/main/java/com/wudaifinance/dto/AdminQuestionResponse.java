package com.wudaifinance.dto;

import com.wudaifinance.entity.Question;
import com.wudaifinance.model.enums.Plan;

import java.time.Instant;

public record AdminQuestionResponse(Long id, String userEmail, String userName, Plan plan, String content, String instrument,
                                    Question.Status status, String aiDraft, String answer, Instant createdAt) {
}
