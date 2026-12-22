package com.wudaifinance.controller;

import com.wudaifinance.dto.*;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.MarketService;
import com.wudaifinance.service.NewsService;
import com.wudaifinance.service.analysis.AnalysisService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "行情与技术分析")
@RestController
@RequestMapping("/api/instruments")
@PreAuthorize("hasAuthority('" + Permissions.MARKET_READ + "')")
public class MarketController {
    private final MarketService market;
    private final AnalysisService analysis;
    private final NewsService news;

    public MarketController(MarketService market, AnalysisService analysis, NewsService news) {
        this.market = market;
        this.analysis = analysis;
        this.news = news;
    }

    @GetMapping
    public List<QuoteResponse> quotes() {
        return market.quotes();
    }

    @GetMapping("/{id}/analysis")
    public AnalysisService.Report analysis(@PathVariable Long id) {
        return analysis.analyze(market.get(id));
    }

    @GetMapping("/{id}/articles")
    public List<ArticleResponse> articles(@PathVariable Long id) {
        return news.related(id);
    }

    @PutMapping("/{id}/watch")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void watch(@PathVariable Long id) {
        market.watch(id);
    }

    @DeleteMapping("/{id}/watch")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unwatch(@PathVariable Long id) {
        market.unwatch(id);
    }
}
