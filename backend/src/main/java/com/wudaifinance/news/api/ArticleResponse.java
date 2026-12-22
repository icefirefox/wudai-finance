package com.wudaifinance.news.api;

import java.time.Instant;
import java.util.List;

public record ArticleResponse(Long id, String source, ArticleCategory category, String title, String url, String excerpt,
                              Instant publishedAt, String summary, String sentiment, Integer importance, List<String> symbols) {
}
