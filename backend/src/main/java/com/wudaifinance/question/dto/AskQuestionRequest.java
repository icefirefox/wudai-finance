package com.wudaifinance.question.dto;

import jakarta.validation.constraints.*;

public record AskQuestionRequest(
        @NotBlank(message = "请填写问题") @Size(max = 2000, message = "问题不能超过 2000 字") String content,
        Long instrumentId) {
}
