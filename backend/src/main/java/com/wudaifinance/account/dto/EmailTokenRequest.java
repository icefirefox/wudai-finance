package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;

public record EmailTokenRequest(@NotBlank(message = "链接不完整") String token) {
}
