package com.wudaifinance.news.entity;

import com.wudaifinance.news.api.ArticleCategory;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Article {
    public enum AiStatus { PENDING, DONE, FAILED, SKIPPED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long sourceId;
    private String sourceName;
    @Enumerated(EnumType.STRING)
    private ArticleCategory category;
    private String title;
    private String url;
    private String urlHash;
    private String excerpt = "";
    private Instant publishedAt;
    private Instant collectedAt = Instant.now();
    @Enumerated(EnumType.STRING)
    private AiStatus aiStatus = AiStatus.PENDING;
    private int aiAttempts;
    private String aiSummary;
    private String aiSentiment;
    private Integer aiImportance;
    /** 以逗号包围，如 ",AAPL,MSFT,"，便于按代码精确匹配。 */
    private String symbols = "";

    public Long getId() {
        return id;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public ArticleCategory getCategory() {
        return category;
    }

    public void setCategory(ArticleCategory category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getUrlHash() {
        return urlHash;
    }

    public void setUrlHash(String urlHash) {
        this.urlHash = urlHash;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public void setExcerpt(String excerpt) {
        this.excerpt = excerpt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(Instant collectedAt) {
        this.collectedAt = collectedAt;
    }

    public AiStatus getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(AiStatus aiStatus) {
        this.aiStatus = aiStatus;
    }

    public int getAiAttempts() {
        return aiAttempts;
    }

    public void setAiAttempts(int aiAttempts) {
        this.aiAttempts = aiAttempts;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
    }

    public String getAiSentiment() {
        return aiSentiment;
    }

    public void setAiSentiment(String aiSentiment) {
        this.aiSentiment = aiSentiment;
    }

    public Integer getAiImportance() {
        return aiImportance;
    }

    public void setAiImportance(Integer aiImportance) {
        this.aiImportance = aiImportance;
    }

    public String getSymbols() {
        return symbols;
    }

    public void setSymbols(String symbols) {
        this.symbols = symbols;
    }
}
