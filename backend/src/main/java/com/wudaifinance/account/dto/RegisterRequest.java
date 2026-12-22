package com.wudaifinance.account.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank(message = "请填写邮箱") @Email(message = "邮箱格式不正确") @Size(max = 254, message = "邮箱过长") String email,
        // BCrypt 只使用前 72 字节
        @NotNull(message = "请填写密码") @Size(min = 8, max = 72, message = "密码长度应为 8 到 72 位") String password,
        @NotBlank(message = "请填写昵称") @Size(max = 60, message = "昵称过长") String displayName,
        @NotBlank(message = "请选择时区") String timeZone) {
}
