package com.wudaifinance.research.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record ResearchDraft(
        @JsonPropertyDescription("中文正文，纯文本，可用空行分段，不使用 Markdown") String body,
        @JsonPropertyDescription("正文实际引用的资讯编号") List<Integer> sources) {
}
