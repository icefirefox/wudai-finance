package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Replaces the user's roles with exactly these role codes. */
public record UpdateUserRolesRequest(
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> roleCodes
) {
}
