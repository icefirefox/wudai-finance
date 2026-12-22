package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateActionRequest(
        @NotBlank @Size(max = 100)
        @Pattern(regexp = "[a-z][a-z0-9-]*(:[a-z0-9-]+)+", message = "格式如 report:export，只能用小写字母、数字、连字符和冒号")
        String code,
        @NotBlank @Size(max = 50) String name
) {
}
