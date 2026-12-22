package com.wudaifinance.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** wudai.jobs-enabled=false 时本实例只提供网页和接口，不跑后台任务。 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "wudai.jobs-enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
