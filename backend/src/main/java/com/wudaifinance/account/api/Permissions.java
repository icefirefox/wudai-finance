package com.wudaifinance.account.api;

/** 代码中检查的权限码，与 app_action.code 对应。新增时须同时用 Flyway 迁移写入 app_action 并归入菜单。 */
public final class Permissions {

    public static final String MARKET_READ = "market:read";
    public static final String NEWS_READ = "news:read";
    public static final String QUESTION_ASK = "question:ask";
    public static final String TASK_USE = "task:use";
    public static final String MESSAGE_READ = "message:read";
    public static final String QUESTION_ANSWER = "question:answer";
    public static final String BROADCAST_SEND = "broadcast:send";
    public static final String INSTRUMENT_MANAGE = "instrument:manage";
    public static final String SOURCE_MANAGE = "source:manage";
    public static final String DASHBOARD_VIEW = "dashboard:view";
    public static final String USER_READ = "user:read";
    public static final String USER_ROLE = "user:role";
    public static final String USER_PLAN = "user:plan";
    public static final String USER_STATUS = "user:status";
    public static final String ROLE_READ = "role:read";
    public static final String ROLE_MANAGE = "role:manage";
    public static final String MENU_READ = "menu:read";
    public static final String MENU_MANAGE = "menu:manage";

    private Permissions() {
    }
}
