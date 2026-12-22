package com.wudaifinance.news.service;

import com.wudaifinance.market.api.InstrumentInfo;
import com.wudaifinance.market.api.Instruments;
import com.wudaifinance.news.api.ArticleCategory;
import com.wudaifinance.news.api.ArticleResponse;
import com.wudaifinance.news.api.News;
import com.wudaifinance.news.entity.Article;
import com.wudaifinance.news.repository.ArticleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class NewsService implements News {
    private final ArticleRepository articles;
    private final Instruments instruments;

    public NewsService(ArticleRepository articles, Instruments instruments) {
        this.articles = articles;
        this.instruments = instruments;
    }

    @Transactional(readOnly = true)
    public Page<ArticleResponse> search(List<ArticleCategory> categories, String q, Pageable page) {
        List<ArticleCategory> wanted = categories.isEmpty() ? List.of(ArticleCategory.values()) : categories;
        return articles.search(wanted, q.trim().toLowerCase(Locale.ROOT), PageRequest.of(page.getPageNumber(), page.getPageSize())).map(NewsService::view);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleResponse> related(Long instrumentId) {
        InstrumentInfo i = instruments.require(instrumentId);
        return articles.related("," + i.symbol() + ",", i.name(), PageRequest.of(0, 10)).stream().map(NewsService::view).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleResponse> latest(int limit) {
        return articles.search(List.of(ArticleCategory.values()), "", PageRequest.of(0, limit)).map(NewsService::view).getContent();
    }

    private static ArticleResponse view(Article a) {
        return new ArticleResponse(a.getId(), a.getSourceName(), a.getCategory(), a.getTitle(), a.getUrl(), a.getExcerpt(),
                a.getPublishedAt(), a.getAiSummary(), a.getAiSentiment(), a.getAiImportance(),
                Arrays.stream(a.getSymbols().split(",")).filter(s -> !s.isBlank()).toList());
    }
}
