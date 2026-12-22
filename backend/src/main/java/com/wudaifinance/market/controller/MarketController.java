package com.wudaifinance.market.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.market.api.StockAnalysis;
import com.wudaifinance.market.api.StockReport;
import com.wudaifinance.market.dto.QuoteResponse;
import com.wudaifinance.market.service.MarketService;
import io.swagger.v3.oas.annotations.tags.Tag;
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
    private final StockAnalysis analysis;

    public MarketController(MarketService market, StockAnalysis analysis) {
        this.market = market;
        this.analysis = analysis;
    }

    @GetMapping
    public List<QuoteResponse> quotes() {
        return market.quotes();
    }

    @GetMapping("/{id}/analysis")
    public StockReport analysis(@PathVariable Long id) {
        return analysis.analyze(id);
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
