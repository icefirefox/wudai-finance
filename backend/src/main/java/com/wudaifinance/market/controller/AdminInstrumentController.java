package com.wudaifinance.market.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.market.dto.CreateInstrumentRequest;
import com.wudaifinance.market.dto.InstrumentAdminResponse;
import com.wudaifinance.market.service.MarketService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "后台：证券")
@RestController
@PreAuthorize("hasAuthority('" + Permissions.INSTRUMENT_MANAGE + "')")
@RequestMapping("/api/admin/instruments")
public class AdminInstrumentController {
    private final MarketService market;
    private final TaskExecutor executor;

    public AdminInstrumentController(MarketService market, @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.market = market;
        this.executor = executor;
    }

    @GetMapping
    public List<InstrumentAdminResponse> list() {
        return market.listForAdmin();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InstrumentAdminResponse add(@Valid @RequestBody CreateInstrumentRequest request) {
        return market.add(request.symbol(), request.exchange(), request.name(), request.currency());
    }

    @PostMapping("/sync")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sync() {
        executor.execute(market::syncAll);
    }
}
