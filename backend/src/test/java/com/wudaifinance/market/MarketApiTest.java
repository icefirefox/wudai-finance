package com.wudaifinance.market;

import com.wudaifinance.support.ApiTest;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 行情、自选与技术分析。 */
class MarketApiTest extends ApiTest {

    @Test
    void quotesWatchlistAndAnalysis() throws Exception {
        String token = user("viewer");
        market.add("aaa", "", "甲公司", "USD");
        long id = jdbc.queryForObject("select id from instrument", Long.class);
        as(token, put("/api/instruments/{id}/watch", id)).andExpect(status().isNoContent());
        as(token, get("/api/instruments")).andExpect(jsonPath("$[0].symbol").value("AAA")).andExpect(jsonPath("$[0].watched").value(true))
                .andExpect(jsonPath("$[0].spark", hasSize(30)));
        as(token, get("/api/instruments/{id}/analysis", id)).andExpect(jsonPath("$.bars", hasSize(500)))
                .andExpect(jsonPath("$.lines.ma20", hasSize(500))).andExpect(jsonPath("$.signals", hasSize(7)));
    }
}
