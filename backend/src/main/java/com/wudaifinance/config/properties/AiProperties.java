package com.wudaifinance.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;
import java.util.Map;

/** wudai.ai.*：可选的服务端模型。一个都不启用时，内容由规则模板生成。 */
@ConfigurationProperties("wudai.ai")
public record AiProperties(
        String defaultModel,
        @DefaultValue List<String> fallback,
        @DefaultValue Map<String, Model> models,
        @DefaultValue("10") int articlesPerRun) {

    private static final Model EMPTY = new Model(false, null, null, null);

    public Model model(String id) {
        return models.getOrDefault(id, EMPTY);
    }

    public record Model(boolean enabled, String baseUrl, String apiKey, String model) {
    }
}
