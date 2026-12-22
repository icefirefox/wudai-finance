package com.wudaifinance.news.dto;

import com.wudaifinance.news.api.ArticleCategory;
import com.wudaifinance.news.entity.FeedSource;
import java.time.Instant;

public record FeedSourceResponse(Long id, String name, String url, ArticleCategory category, boolean enabled,
                                 Instant fetchedAt, String lastError) {

    public static FeedSourceResponse from(FeedSource s) {
        return new FeedSourceResponse(s.getId(), s.getName(), s.getUrl(), s.getCategory(), s.isEnabled(), s.getFetchedAt(), s.getLastError());
    }
}
