package com.wudaifinance.account.api;

/** 其他模块可以看到的用户信息。plan 和 taskQuota 已按到期时间折算。 */
public record Account(Long id, String email, String displayName, boolean emailVerified, boolean digestOptIn,
                      String unsubscribeToken, String timeZone, Plan plan, int taskQuota) {
}
