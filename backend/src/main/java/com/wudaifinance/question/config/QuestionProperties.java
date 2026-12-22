package com.wudaifinance.question.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("wudai.question")
public record QuestionProperties(@DefaultValue("20") int dailyLimit) {
}
