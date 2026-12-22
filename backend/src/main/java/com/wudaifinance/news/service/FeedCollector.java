package com.wudaifinance.news.service;

import com.wudaifinance.common.util.Texts;
import com.wudaifinance.news.api.ArticleCategory;
import com.wudaifinance.news.client.FeedClient;
import com.wudaifinance.news.entity.Article;
import com.wudaifinance.news.entity.FeedSource;
import com.wudaifinance.news.repository.ArticleRepository;
import com.wudaifinance.news.repository.FeedSourceRepository;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.util.Date;

/** 把各来源的新条目入库。只保存标题、摘要和原文链接，不保存全文。 */
@Service
public class FeedCollector {
    private static final Logger log = LoggerFactory.getLogger(FeedCollector.class);
    private final FeedSourceRepository sources;
    private final ArticleRepository articles;
    private final FeedClient feeds;

    public FeedCollector(FeedSourceRepository sources, ArticleRepository articles, FeedClient feeds) {
        this.sources = sources;
        this.articles = articles;
        this.feeds = feeds;
    }

    @Scheduled(fixedDelayString = "${wudai.feed.interval:PT15M}", initialDelayString = "PT10S")
    public synchronized void collectAll() {
        for (FeedSource s : sources.findByEnabledTrue()) {
            try {
                int added = store(s, feeds.fetch(s.getUrl()));
                s.setLastError(null);
                s.setFetchedAt(Instant.now());
                if (added > 0) log.info("{} 新增 {} 条", s.getName(), added);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("抓取 {} 失败：{}", s.getName(), Texts.errorOf(e));
                s.setLastError(Texts.errorOf(e));
            }
            sources.save(s);
        }
    }

    int store(FeedSource s, SyndFeed feed) {
        int added = 0;
        for (SyndEntry e : feed.getEntries()) {
            String url = e.getLink() == null ? "" : e.getLink().trim();
            String title = plain(e.getTitle());
            if (!url.matches("(?i)https?://.+") || url.length() > 1000 || title.isBlank()) continue;
            String hash = Texts.sha256(url);
            if (articles.existsByUrlHash(hash)) continue;
            Article a = new Article();
            a.setSourceId(s.getId());
            a.setSourceName(s.getName());
            a.setCategory(s.getCategory());
            a.setTitle(Texts.truncate(title, 500));
            a.setUrl(url);
            a.setUrlHash(hash);
            a.setExcerpt(Texts.truncate(plain(e.getDescription() == null ? null : e.getDescription().getValue()), 2000));
            Date published = e.getPublishedDate() != null ? e.getPublishedDate() : e.getUpdatedDate();
            Instant now = Instant.now();
            a.setPublishedAt(published == null || published.toInstant().isAfter(now) ? now : published.toInstant());
            // 上市与公告类条目本身就是结构化短句，不需要 AI 摘要
            if (s.getCategory() != ArticleCategory.NEWS) a.setAiStatus(Article.AiStatus.SKIPPED);
            try {
                articles.saveAndFlush(a);
                added++;
            } catch (DataIntegrityViolationException duplicate) {
                // 另一实例已写入同一条
            }
        }
        return added;
    }

    static String plain(String html) {
        if (html == null) return "";
        return HtmlUtils.htmlUnescape(html.replaceAll("(?s)<[^>]*>", " ")).replaceAll("\\s+", " ").trim();
    }
}
