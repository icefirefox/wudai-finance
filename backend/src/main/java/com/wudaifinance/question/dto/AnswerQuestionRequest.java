package com.wudaifinance.question.dto;

import jakarta.validation.constraints.*;

public record AnswerQuestionRequest(
        @NotBlank(message = "请填写回复") @Size(max = 20000, message = "回复过长") String answer,
        boolean email) {
}
