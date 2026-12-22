package com.wudaifinance.news.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.common.dto.EnabledRequest;
import com.wudaifinance.news.dto.CreateFeedSourceRequest;
import com.wudaifinance.news.dto.FeedSourceResponse;
import com.wudaifinance.news.service.FeedCollector;
import com.wudaifinance.news.service.FeedSourceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "后台：资讯来源")
@RestController
@PreAuthorize("hasAuthority('" + Permissions.CONTENT_MANAGE + "')")
@RequestMapping("/api/admin/sources")
public class AdminFeedSourceController {
    private final FeedSourceService sources;
    private final FeedCollector collector;
    private final TaskExecutor executor;

    public AdminFeedSourceController(FeedSourceService sources, FeedCollector collector, @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.sources = sources;
        this.collector = collector;
        this.executor = executor;
    }

    @GetMapping
    public List<FeedSourceResponse> list() {
        return sources.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedSourceResponse add(@Valid @RequestBody CreateFeedSourceRequest request) {
        return sources.add(request);
    }

    @PutMapping("/{id}/enabled")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setEnabled(@PathVariable Long id, @Valid @RequestBody EnabledRequest request) {
        sources.setEnabled(id, request.enabled());
    }

    @PostMapping("/collect")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void collect() {
        executor.execute(collector::collectAll);
    }
}
