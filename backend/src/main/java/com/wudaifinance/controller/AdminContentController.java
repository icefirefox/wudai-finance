package com.wudaifinance.controller;

import com.wudaifinance.dto.*;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.FeedCollector;
import com.wudaifinance.service.MarketService;
import com.wudaifinance.service.NewsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "后台：证券与资讯来源")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('" + Permissions.CONTENT_MANAGE + "')")
public class AdminContentController {
    private final MarketService market;
    private final NewsService news;
    private final FeedCollector collector;
    private final TaskExecutor executor;

    public AdminContentController(MarketService market, NewsService news, FeedCollector collector, @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.market = market;
        this.news = news;
        this.collector = collector;
        this.executor = executor;
    }

    @GetMapping("/instruments")
    public List<InstrumentAdminResponse> instruments() {
        return market.listForAdmin();
    }

    @PostMapping("/instruments")
    @ResponseStatus(HttpStatus.CREATED)
    public InstrumentAdminResponse addInstrument(@Valid @RequestBody CreateInstrumentRequest request) {
        return InstrumentAdminResponse.from(market.add(request.symbol(), request.exchange(), request.name(), request.currency()));
    }

    @PostMapping("/instruments/sync")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void syncInstruments() {
        executor.execute(market::syncAll);
    }

    @GetMapping("/sources")
    public List<FeedSourceResponse> sources() {
        return news.listSources();
    }

    @PostMapping("/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedSourceResponse addSource(@Valid @RequestBody CreateFeedSourceRequest request) {
        return news.addSource(request);
    }

    @PutMapping("/sources/{id}/enabled")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setSourceEnabled(@PathVariable Long id, @Valid @RequestBody EnabledRequest request) {
        news.setSourceEnabled(id, request.enabled());
    }

    @PostMapping("/sources/collect")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void collect() {
        executor.execute(collector::collectAll);
    }
}
