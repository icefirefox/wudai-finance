package com.wudaifinance.account.api;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** wudai.quota.*：各套餐的定时提醒数量。 */
@ConfigurationProperties("wudai.quota")
public record PlanQuota(@DefaultValue("10") int freeTasks, @DefaultValue("50") int proTasks) {
}
