package com.wudaifinance.ai.service;

import com.wudaifinance.ai.api.AiGenerator;
import com.wudaifinance.ai.client.LlmClient;
import com.wudaifinance.ai.client.LlmClientRegistry;
import com.wudaifinance.common.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 依次尝试各个已启用的模型。 */
@Service
public class AiService implements AiGenerator {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final LlmClientRegistry registry;
    private final String system;

    public AiService(LlmClientRegistry registry, @Value("classpath:prompts/system.st") Resource system) throws IOException {
        this.registry = registry;
        this.system = system.getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public boolean enabled() {
        return !registry.isEmpty();
    }

    @Override
    public <T> T generate(Resource template, Map<String, Object> variables, Class<T> type, boolean simple) {
        String prompt = new PromptTemplate(template).render(variables);
        RuntimeException last = new IllegalStateException("没有启用任何模型");
        for (LlmClient client : registry.chain()) {
            try {
                return client.complete(system, prompt, type, simple);
            } catch (RuntimeException e) {
                log.warn("模型 {} 调用失败：{}", client.id(), Texts.errorOf(e));
                last = e;
            }
        }
        throw last;
    }
}
