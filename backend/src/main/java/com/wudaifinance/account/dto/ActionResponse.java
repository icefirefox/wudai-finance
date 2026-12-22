package com.wudaifinance.account.dto;

import com.wudaifinance.account.entity.Action;

public record ActionResponse(Long id, String code, String name, boolean builtin) {

    public static ActionResponse from(Action a) {
        return new ActionResponse(a.getId(), a.getCode(), a.getName(), a.isBuiltin());
    }
}
