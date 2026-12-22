package com.wudaifinance.model.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.wudaifinance.model.enums.Sentiment;

import java.util.List;

public record ArticleInsight(
        @JsonPropertyDescription("两到三句中文摘要，只写原文已有的事实") String summary,
        @JsonPropertyDescription("该消息对相关公司或市场的影响方向") Sentiment sentiment,
        @JsonPropertyDescription("对投资者的重要程度，1 最低，5 最高") int importance,
        @JsonPropertyDescription("原文明确提到的上市公司股票代码，大写；没有则为空数组") List<String> symbols) {
}
