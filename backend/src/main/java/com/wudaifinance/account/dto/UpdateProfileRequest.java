package com.wudaifinance.account.dto;

import jakarta.validation.constraints.*;

public record UpdateProfileRequest(
        @NotBlank(message = "请填写昵称") @Size(max = 60, message = "昵称过长") String displayName,
        @NotBlank(message = "请选择时区") String timeZone,
        boolean digestOptIn) {
}
