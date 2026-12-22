package com.wudaifinance.account.dto;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
