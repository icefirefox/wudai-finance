package com.wudaifinance.dto;

import com.wudaifinance.entity.Article;
import com.wudaifinance.model.enums.ArticleCategory;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

public record ArticleResponse(Long id, String source, ArticleCategory category, String title, String url, String excerpt,
                              Instant publishedAt, String summary, String sentiment, Integer importance, List<String> symbols) {

    public static ArticleResponse from(Article a) {
        return new ArticleResponse(a.getId(), a.getSourceName(), a.getCategory(), a.getTitle(), a.getUrl(), a.getExcerpt(),
                a.getPublishedAt(), a.getAiSummary(), a.getAiSentiment(), a.getAiImportance(),
                Arrays.stream(a.getSymbols().split(",")).filter(s -> !s.isBlank()).toList());
    }
}
