package com.wudaifinance.news.service;

import com.wudaifinance.ai.api.AiGenerator;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.news.config.FeedProperties;
import com.wudaifinance.news.entity.Article;
import com.wudaifinance.news.model.ArticleInsight;
import com.wudaifinance.news.repository.ArticleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ArticleSummarizer {
    private static final Logger log = LoggerFactory.getLogger(ArticleSummarizer.class);
    private final ArticleRepository articles;
    private final AiGenerator ai;
    private final FeedProperties props;
    private final Resource prompt;

    public ArticleSummarizer(ArticleRepository articles, AiGenerator ai, FeedProperties props,
                             @Value("classpath:prompts/summarize-article.st") Resource prompt) {
        this.articles = articles;
        this.ai = ai;
        this.props = props;
        this.prompt = prompt;
    }

    /** 每轮处理的条数有上限，用来控制 AI 费用。 */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT40S")
    public synchronized void summarizePending() {
        if (!ai.enabled()) return;
        for (Article a : articles.findByAiStatusOrderByPublishedAtDesc(Article.AiStatus.PENDING,
                PageRequest.of(0, props.summariesPerRun()))) {
            a.setAiAttempts(a.getAiAttempts() + 1);
            try {
                ArticleInsight r = ai.generate(prompt, Map.of("title", a.getTitle(), "excerpt", a.getExcerpt()), ArticleInsight.class, true);
                a.setAiSummary(r.summary());
                a.setAiSentiment(r.sentiment().name());
                a.setAiImportance(Math.clamp(r.importance(), 1, 5));
                a.setSymbols(joinSymbols(r.symbols()));
                a.setAiStatus(Article.AiStatus.DONE);
            } catch (RuntimeException e) {
                log.warn("资讯 {} 摘要失败：{}", a.getId(), Texts.errorOf(e));
                if (a.getAiAttempts() >= 3) a.setAiStatus(Article.AiStatus.FAILED);
            }
            articles.save(a);
        }
    }

    static String joinSymbols(List<String> symbols) {
        String s = symbols.stream().filter(x -> x.matches("[A-Z0-9.]{1,12}")).distinct().limit(15).collect(Collectors.joining(","));
        return s.isEmpty() ? "" : "," + s + ",";
    }
}
