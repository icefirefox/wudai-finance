package com.wudaifinance.dto;

import com.wudaifinance.entity.FeedSource;
import com.wudaifinance.model.enums.ArticleCategory;

import java.time.Instant;

public record FeedSourceResponse(Long id, String name, String url, ArticleCategory category, boolean enabled,
                                 Instant fetchedAt, String lastError) {

    public static FeedSourceResponse from(FeedSource s) {
        return new FeedSourceResponse(s.getId(), s.getName(), s.getUrl(), s.getCategory(), s.isEnabled(), s.getFetchedAt(), s.getLastError());
    }
}
