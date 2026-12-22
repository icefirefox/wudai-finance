package com.wudaifinance.account.dto;

import com.wudaifinance.account.entity.Action;
import com.wudaifinance.account.entity.Role;
import java.util.List;

public record RoleResponse(
        String code,
        String name,
        String description,
        boolean builtin,
        List<String> actions
) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.isBuiltin(),
                role.getActions().stream().map(Action::getCode).sorted().toList());
    }
}
