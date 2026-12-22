package com.wudaifinance.account.api;

/** 代码中检查的权限码。新增时必须同时用 Flyway 迁移写入 app_permission 表。 */
public final class Permissions {

    public static final String MARKET_READ = "market:read";
    public static final String QUESTION_ASK = "question:ask";
    public static final String TASK_USE = "task:use";
    public static final String MESSAGE_READ = "message:read";
    public static final String QUESTION_ANSWER = "question:answer";
    public static final String BROADCAST_SEND = "broadcast:send";
    public static final String CONTENT_MANAGE = "content:manage";
    public static final String USER_READ = "user:read";
    public static final String USER_MANAGE = "user:manage";
    public static final String ROLE_READ = "role:read";
    public static final String ROLE_MANAGE = "role:manage";

    private Permissions() {
    }
}
