package com.wudaifinance.news;

import com.wudaifinance.news.service.ArticleSummarizer;
import com.wudaifinance.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 资讯摘要、关联与搜索。 */
class NewsApiTest extends ApiTest {

    @Autowired ArticleSummarizer summarizer;

    @Test
    void articlesAreSummarizedAndSearchable() throws Exception {
        String token = user("viewer");
        market.add("aaa", "", "甲公司", "USD");
        long id = jdbc.queryForObject("select id from instrument", Long.class);
        jdbc.update("""
                insert into article (source_name, category, title, url, url_hash, published_at)
                values ('s', 'NEWS', '某条新闻', 'https://example.com/1', 'h1', now()), ('s', 'LISTING', 'New Listing', 'https://example.com/2', 'h2', now())""");
        summarizer.summarizePending();
        as(token, get("/api/instruments/{id}/articles", id)).andExpect(jsonPath("$[0].summary").value("摘要"))
                .andExpect(jsonPath("$[0].symbols", contains("AAA"))).andExpect(jsonPath("$[0].importance").value(5));
        as(token, get("/api/articles?category=LISTING&q=new")).andExpect(jsonPath("$.items", hasSize(1)));
        as(token, get("/api/articles?q=不存在的词")).andExpect(jsonPath("$.items", empty()));
        as(token, get("/api/articles")).andExpect(jsonPath("$.totalElements").value(2));
    }
}
