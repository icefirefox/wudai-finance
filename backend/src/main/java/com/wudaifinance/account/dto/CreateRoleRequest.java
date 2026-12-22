package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateRoleRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$",
                message = "must be 2-50 characters: uppercase letters, digits and '_', starting with a letter")
        String code,

        @NotBlank @Size(max = 100) String name,

        @Size(max = 500) String description,

        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 100) String> permissions
) {
}
