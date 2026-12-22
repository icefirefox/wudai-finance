package com.wudaifinance.account.dto;

import com.wudaifinance.account.entity.Permission;
import com.wudaifinance.account.entity.Role;
import java.util.List;

public record RoleResponse(
        String code,
        String name,
        String description,
        boolean builtin,
        List<String> permissions
) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.isBuiltin(),
                role.getPermissions().stream().map(Permission::getCode).sorted().toList());
    }
}
