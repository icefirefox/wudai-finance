package com.wudaifinance.client.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.core.JsonValue;
import com.anthropic.models.beta.messages.BetaJsonOutputFormat;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.wudaifinance.config.properties.AiProperties;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** Claude，使用官方 Java SDK，结构化输出由接口保证。 */
@Component
@ConditionalOnProperty(prefix = "wudai.ai.models.claude", name = "enabled", havingValue = "true")
public class ClaudeLlmClient implements LlmClient {

    private final AnthropicClient client;
    private final String model;

    public ClaudeLlmClient(AiProperties props) {
        AiProperties.Model cfg = props.model(id());
        if (cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            throw new IllegalStateException("已启用 Claude，但未设置 ANTHROPIC_API_KEY");
        }
        var builder = AnthropicOkHttpClient.builder().apiKey(cfg.apiKey()).timeout(Duration.ofMinutes(3)).maxRetries(1);
        if (cfg.baseUrl() != null && !cfg.baseUrl().isBlank()) {
            builder.baseUrl(cfg.baseUrl());
        }
        this.client = builder.build();
        this.model = cfg.model();
    }

    @Override
    public String id() {
        return "claude";
    }

    @Override
    public <T> T complete(String system, String prompt, Class<T> type, boolean simple) {
        // SDK 自带的结构推导与 Spring AI 依赖的 victools 版本冲突，这里统一用 Spring AI 的转换器
        BeanOutputConverter<T> converter = new BeanOutputConverter<>(type);
        var params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(16000L)
                .system(system)
                .addUserMessage(prompt)
                // 被安全策略误拦时由服务端自动换模型重答
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .fallbacksDefault()
                .outputConfig(BetaOutputConfig.builder()
                        .effort(simple ? BetaOutputConfig.Effort.LOW : BetaOutputConfig.Effort.MEDIUM)
                        .format(BetaJsonOutputFormat.builder().schema(schema(converter)).build())
                        .build())
                .build();
        var response = client.beta().messages().create(params);
        BetaStopReason stop = response.stopReason().orElse(null);
        if (!BetaStopReason.END_TURN.equals(stop)) {
            throw new IllegalStateException("模型未返回可用结果：" + stop);
        }
        return converter.convert(response.content().stream().flatMap(b -> b.text().stream()).reduce((first, last) -> last)
                .orElseThrow(() -> new IllegalStateException("模型返回为空")).text());
    }

    private static BetaJsonOutputFormat.Schema schema(BeanOutputConverter<?> converter) {
        var builder = BetaJsonOutputFormat.Schema.builder();
        clean(converter.getJsonSchemaMap()).forEach((k, v) -> builder.putAdditionalProperty(k, JsonValue.from(v)));
        return builder.build();
    }

    /** 去掉 $schema 以及 int32 这类接口不需要的数字格式标注。 */
    private static Map<String, Object> clean(Map<?, ?> node) {
        Map<String, Object> out = new LinkedHashMap<>();
        node.forEach((k, v) -> {
            if (!"$schema".equals(k) && !("format".equals(k) && v instanceof String)) {
                out.put((String) k, v instanceof Map<?, ?> m ? clean(m) : v);
            }
        });
        return out;
    }
}
