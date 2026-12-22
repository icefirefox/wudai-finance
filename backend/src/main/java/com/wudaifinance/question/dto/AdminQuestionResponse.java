package com.wudaifinance.question.dto;

import com.wudaifinance.account.api.Plan;
import com.wudaifinance.question.model.QuestionStatus;
import java.time.Instant;

public record AdminQuestionResponse(Long id, String userEmail, String userName, Plan plan, String content, String instrument,
                                    QuestionStatus status, String aiDraft, String answer, Instant createdAt) {
}
