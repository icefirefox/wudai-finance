package com.wudaifinance.service;

import com.wudaifinance.client.llm.LlmClient;
import com.wudaifinance.client.llm.LlmClientRegistry;
import com.wudaifinance.model.ai.ArticleInsight;
import com.wudaifinance.model.ai.ResearchDraft;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 所有 AI 用途集中在这里。提示词在 resources/prompts。 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final LlmClientRegistry registry;
    private final String system;
    private final PromptTemplate summarize;
    private final PromptTemplate answer;
    private final PromptTemplate digest;

    public AiService(LlmClientRegistry registry,
                     @Value("classpath:prompts/system.st") Resource system,
                     @Value("classpath:prompts/summarize-article.st") Resource summarize,
                     @Value("classpath:prompts/answer-question.st") Resource answer,
                     @Value("classpath:prompts/daily-digest.st") Resource digest) throws IOException {
        this.registry = registry;
        this.system = system.getContentAsString(StandardCharsets.UTF_8);
        this.summarize = new PromptTemplate(summarize);
        this.answer = new PromptTemplate(answer);
        this.digest = new PromptTemplate(digest);
    }

    public boolean enabled() {
        return !registry.isEmpty();
    }

    public ArticleInsight summarize(String title, String excerpt) {
        return call(summarize.render(Map.of("title", title, "excerpt", excerpt)), ArticleInsight.class, true);
    }

    public ResearchDraft answer(String question, String material) {
        return call(answer.render(Map.of("question", question, "material", material)), ResearchDraft.class, false);
    }

    public ResearchDraft digest(String material) {
        return call(digest.render(Map.of("material", material)), ResearchDraft.class, false);
    }

    /** 依次尝试各个模型，全部失败才抛出最后一个错误。 */
    private <T> T call(String prompt, Class<T> type, boolean simple) {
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
