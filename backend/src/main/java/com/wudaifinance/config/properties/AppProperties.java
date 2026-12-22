package com.wudaifinance.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** wudai.*：业务配置。每一项的含义见 application.yml。 */
@ConfigurationProperties("wudai")
public record AppProperties(
        @DefaultValue("http://localhost:8080") String publicUrl,
        @DefaultValue("") String mailFrom,
        @DefaultValue("false") boolean demoData,
        @DefaultValue Quota quota,
        @DefaultValue Market market,
        @DefaultValue Feed feed) {

    public record Quota(@DefaultValue("10") int freeTasks,
                        @DefaultValue("50") int proTasks,
                        @DefaultValue("20") int questionsPerDay) {
    }

    public record Market(@DefaultValue("demo") String provider,
                         @DefaultValue("") String twelvedataKey,
                         @DefaultValue("https://api.twelvedata.com") String twelvedataUrl,
                         @DefaultValue("8s") Duration requestInterval) {
    }

    public record Feed(@DefaultValue("") String userAgent) {
    }
}
