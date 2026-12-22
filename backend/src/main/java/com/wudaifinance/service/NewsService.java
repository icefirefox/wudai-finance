package com.wudaifinance.service;

import com.wudaifinance.dto.ArticleResponse;
import com.wudaifinance.dto.CreateFeedSourceRequest;
import com.wudaifinance.dto.FeedSourceResponse;
import com.wudaifinance.entity.FeedSource;
import com.wudaifinance.entity.Instrument;
import com.wudaifinance.exception.ConflictException;
import com.wudaifinance.exception.NotFoundException;
import com.wudaifinance.model.enums.ArticleCategory;
import com.wudaifinance.repository.ArticleRepository;
import com.wudaifinance.repository.FeedSourceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class NewsService {
    private final ArticleRepository articles;
    private final FeedSourceRepository sources;
    private final MarketService market;

    public NewsService(ArticleRepository articles, FeedSourceRepository sources, MarketService market) {
        this.articles = articles;
        this.sources = sources;
        this.market = market;
    }

    @Transactional(readOnly = true)
    public Page<ArticleResponse> search(List<ArticleCategory> categories, String q, Pageable page) {
        List<ArticleCategory> wanted = categories.isEmpty() ? List.of(ArticleCategory.values()) : categories;
        return articles.search(wanted, q.trim().toLowerCase(Locale.ROOT), PageRequest.of(page.getPageNumber(), page.getPageSize())).map(ArticleResponse::from);
    }

    @Transactional(readOnly = true)
    public List<ArticleResponse> related(Long instrumentId) {
        Instrument i = market.get(instrumentId);
        return articles.related("," + i.getSymbol() + ",", i.getName(), PageRequest.of(0, 10)).stream().map(ArticleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<FeedSourceResponse> listSources() {
        return sources.findAllByOrderById().stream().map(FeedSourceResponse::from).toList();
    }

    public FeedSourceResponse addSource(CreateFeedSourceRequest r) {
        if (sources.existsByUrl(r.url())) throw new ConflictException("该地址已添加");
        FeedSource s = new FeedSource();
        s.setName(r.name().trim());
        s.setUrl(r.url());
        s.setCategory(r.category());
        return FeedSourceResponse.from(sources.save(s));
    }

    public void setSourceEnabled(Long id, boolean enabled) {
        sources.findById(id).orElseThrow(() -> new NotFoundException("来源不存在")).setEnabled(enabled);
    }
}
