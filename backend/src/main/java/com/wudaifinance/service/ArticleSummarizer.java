package com.wudaifinance.service;

import com.wudaifinance.config.properties.AiProperties;
import com.wudaifinance.entity.Article;
import com.wudaifinance.model.ai.ArticleInsight;
import com.wudaifinance.repository.ArticleRepository;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ArticleSummarizer {
    private static final Logger log = LoggerFactory.getLogger(ArticleSummarizer.class);
    private final ArticleRepository articles;
    private final AiService ai;
    private final AiProperties props;

    public ArticleSummarizer(ArticleRepository articles, AiService ai, AiProperties props) {
        this.articles = articles;
        this.ai = ai;
        this.props = props;
    }

    /** 每轮处理的条数有上限，用来控制 AI 费用。 */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT40S")
    public synchronized void summarizePending() {
        if (!ai.enabled()) return;
        for (Article a : articles.findByAiStatusOrderByPublishedAtDesc(Article.AiStatus.PENDING,
                PageRequest.of(0, props.articlesPerRun()))) {
            a.setAiAttempts(a.getAiAttempts() + 1);
            try {
                ArticleInsight r = ai.summarize(a.getTitle(), a.getExcerpt());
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
