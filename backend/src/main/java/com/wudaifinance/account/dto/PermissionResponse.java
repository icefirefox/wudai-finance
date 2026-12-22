package com.wudaifinance.account.dto;

import com.wudaifinance.account.entity.Permission;

public record PermissionResponse(
        String code,
        String description
) {

    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(permission.getCode(), permission.getDescription());
    }
}
