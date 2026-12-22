package com.wudaifinance.news.dto;

import com.wudaifinance.news.api.ArticleCategory;
import jakarta.validation.constraints.*;

public record CreateFeedSourceRequest(
        @NotBlank(message = "请填写名称") @Size(max = 100, message = "名称过长") String name,
        @NotBlank(message = "请填写地址") @Size(max = 1000, message = "地址过长")
        @Pattern(regexp = "https://[^/\\s]+\\S*", message = "地址必须以 https:// 开头") String url,
        @NotNull(message = "请选择分类") ArticleCategory category) {
}
