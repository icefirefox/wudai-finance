package com.wudaifinance.news.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.common.dto.PageResponse;
import com.wudaifinance.news.api.ArticleCategory;
import com.wudaifinance.news.api.ArticleResponse;
import com.wudaifinance.news.service.NewsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "资讯", description = "NEWS 新闻 / LISTING 新股上市 / FILING 上市公司公告")
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAuthority('" + Permissions.MARKET_READ + "')")
public class ArticleController {
    private final NewsService news;

    public ArticleController(NewsService news) {
        this.news = news;
    }

    @GetMapping("/articles")
    public PageResponse<ArticleResponse> search(@RequestParam(defaultValue = "") List<ArticleCategory> category,
                                                @RequestParam(defaultValue = "") String q,
                                                @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return PageResponse.from(news.search(category, q, pageable));
    }

    @GetMapping("/instruments/{id}/articles")
    public List<ArticleResponse> related(@PathVariable Long id) {
        return news.related(id);
    }
}
