package com.wudaifinance.ai.client;

import com.wudaifinance.ai.config.AiProperties;
import com.wudaifinance.support.StubServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmClientsTest {
    private StubServer server;

    @BeforeEach
    void start() throws IOException {
        server = new StubServer();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private AiProperties ai(String id, String baseUrl) {
        return new AiProperties(id, List.of(), Map.of(id, new AiProperties.Model(true, baseUrl, "test-key", "test-model")));
    }

    private static final String DRAFT = "{\\\"body\\\":\\\"正文 {x}\\\",\\\"sources\\\":[1,2]}";

    record Draft(String body, List<Integer> sources) {}

    @Test
    void claude() {
        LlmClient client = new ClaudeLlmClient(ai("claude", server.url));
        server.reply = """
                {"id":"msg_1","type":"message","role":"assistant","model":"test-model","content":[{"type":"text","text":"%s"}],
                 "stop_reason":"end_turn","stop_sequence":null,"usage":{"input_tokens":1,"output_tokens":1}}""".formatted(DRAFT);
        assertThat(client.complete("系统", "问题 {x}", Draft.class, true)).isEqualTo(new Draft("正文 {x}", List.of(1, 2)));
        assertThat(server.request).contains("\"fallbacks\":\"default\"", "\"effort\":\"low\"", "json_schema", "\"additionalProperties\":false").doesNotContain("temperature", "$schema", "int32");
        server.reply = server.reply.replace("end_turn", "refusal");
        assertThatThrownBy(() -> client.complete("系统", "问题", Draft.class, false)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void openAiCompatible() {
        LlmClient client = new OpenAiCompatibleLlmClient(ai("openai-compatible", server.url + "/v1"));
        server.reply = """
                {"id":"c1","object":"chat.completion","created":1,"model":"test-model","choices":[{"index":0,"finish_reason":"stop","logprobs":null,
                 "message":{"role":"assistant","refusal":null,"content":"%s"}}],"usage":{"prompt_tokens":1,"completion_tokens":1,"total_tokens":2}}""".formatted(DRAFT);
        assertThat(client.complete("系统", "问题 {x}", Draft.class, true)).isEqualTo(new Draft("正文 {x}", List.of(1, 2)));
        assertThat(server.query).isEqualTo("/v1/chat/completions");
        assertThat(server.request).contains("问题 {x}");
    }
}
