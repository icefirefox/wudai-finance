package com.wudaifinance.account.api;

/** 用户套餐或额度变化。在同一事务内同步发布，监听方可以据此收紧用量。 */
public record PlanChanged(Long userId, int taskQuota) {
}
