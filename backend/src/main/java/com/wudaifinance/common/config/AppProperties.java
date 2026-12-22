package com.wudaifinance.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** wudai.*：各模块共用的配置。模块自己的配置放在各自的 config 包，含义见 application.yml。 */
@ConfigurationProperties("wudai")
public record AppProperties(
        @DefaultValue("http://localhost:8080") String publicUrl,
        @DefaultValue("false") boolean demoData) {
}
