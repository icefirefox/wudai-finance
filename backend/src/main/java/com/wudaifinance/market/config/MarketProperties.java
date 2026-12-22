package com.wudaifinance.market.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("wudai.market")
public record MarketProperties(@DefaultValue("demo") String provider,
                               @DefaultValue("") String twelvedataKey,
                               @DefaultValue("https://api.twelvedata.com") String twelvedataUrl,
                               @DefaultValue("8s") Duration requestInterval) {
}
