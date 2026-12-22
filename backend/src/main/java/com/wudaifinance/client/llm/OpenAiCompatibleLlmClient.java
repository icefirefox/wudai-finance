package com.wudaifinance.client.llm;

import com.wudaifinance.config.properties.AiProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** 任何兼容 OpenAI 接口的服务：DeepSeek、通义千问、OpenAI、本机 Ollama（http://localhost:11434/v1）等。 */
@Component
@ConditionalOnProperty(prefix = "wudai.ai.models.openai-compatible", name = "enabled", havingValue = "true")
public class OpenAiCompatibleLlmClient implements LlmClient {

    private final ChatClient chat;

    public OpenAiCompatibleLlmClient(AiProperties props) {
        AiProperties.Model cfg = props.model(id());
        if (cfg.apiKey() == null || cfg.apiKey().isBlank()) {
            throw new IllegalStateException("已启用 OpenAI 兼容模型，但未设置 OPENAI_API_KEY（本机 Ollama 可填任意值）");
        }
        this.chat = ChatClient.create(OpenAiChatModel.builder().options(OpenAiChatOptions.builder()
                .baseUrl(cfg.baseUrl()).apiKey(cfg.apiKey()).model(cfg.model())
                .timeout(Duration.ofMinutes(3)).maxRetries(1).build()).build());
    }

    @Override
    public String id() {
        return "openai-compatible";
    }

    @Override
    public <T> T complete(String system, String prompt, Class<T> type, boolean simple) {
        T result = chat.prompt().system(system).user(u -> u.text("{prompt}").param("prompt", prompt)).call().entity(type);
        if (result == null) {
            throw new IllegalStateException("模型返回为空");
        }
        return result;
    }
}
