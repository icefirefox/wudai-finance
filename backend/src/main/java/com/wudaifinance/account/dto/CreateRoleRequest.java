package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateRoleRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$",
                message = "须为 2 到 50 位大写字母、数字或下划线，以字母开头")
        String code,

        @NotBlank @Size(max = 100) String name,

        @Size(max = 500) String description,

        @NotNull @Size(max = 1000) List<@NotBlank @Size(max = 100) String> actions
) {
}
