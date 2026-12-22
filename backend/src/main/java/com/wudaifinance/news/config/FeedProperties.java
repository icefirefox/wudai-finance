package com.wudaifinance.news.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("wudai.feed")
public record FeedProperties(@DefaultValue("") String userAgent, @DefaultValue("10") int summariesPerRun) {
}
