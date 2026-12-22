package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Replaces name, description and the full permission list of a role. The code cannot change. */
public record UpdateRoleRequest(
        @NotBlank @Size(max = 100) String name,

        @Size(max = 500) String description,

        @NotNull @Size(max = 100) List<@NotBlank @Size(max = 100) String> permissions
) {
}
