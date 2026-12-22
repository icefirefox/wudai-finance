package com.wudaifinance.controller;

import com.wudaifinance.dto.ArticleResponse;
import com.wudaifinance.dto.PageResponse;
import com.wudaifinance.model.enums.ArticleCategory;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.NewsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "资讯", description = "NEWS 新闻 / LISTING 新股上市 / FILING 上市公司公告")
@RestController
@RequestMapping("/api/articles")
@PreAuthorize("hasAuthority('" + Permissions.MARKET_READ + "')")
public class ArticleController {
    private final NewsService news;

    public ArticleController(NewsService news) {
        this.news = news;
    }

    @GetMapping
    public PageResponse<ArticleResponse> search(@RequestParam(defaultValue = "") List<ArticleCategory> category,
                                                @RequestParam(defaultValue = "") String q,
                                                @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return PageResponse.from(news.search(category, q, pageable));
    }
}
