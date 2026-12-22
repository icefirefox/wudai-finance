package com.wudaifinance.news.service;

import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.news.dto.CreateFeedSourceRequest;
import com.wudaifinance.news.dto.FeedSourceResponse;
import com.wudaifinance.news.entity.FeedSource;
import com.wudaifinance.news.repository.FeedSourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class FeedSourceService {
    private final FeedSourceRepository sources;

    public FeedSourceService(FeedSourceRepository sources) {
        this.sources = sources;
    }

    @Transactional(readOnly = true)
    public List<FeedSourceResponse> list() {
        return sources.findAllByOrderById().stream().map(FeedSourceResponse::from).toList();
    }

    public FeedSourceResponse add(CreateFeedSourceRequest r) {
        if (sources.existsByUrl(r.url())) throw new ConflictException("该地址已添加");
        FeedSource s = new FeedSource();
        s.setName(r.name().trim());
        s.setUrl(r.url());
        s.setCategory(r.category());
        return FeedSourceResponse.from(sources.save(s));
    }

    public void setEnabled(Long id, boolean enabled) {
        sources.findById(id).orElseThrow(() -> new NotFoundException("来源不存在")).setEnabled(enabled);
    }
}
