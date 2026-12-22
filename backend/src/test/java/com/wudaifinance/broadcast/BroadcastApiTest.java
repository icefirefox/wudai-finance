package com.wudaifinance.broadcast;

import com.wudaifinance.account.api.Plan;
import com.wudaifinance.account.service.PlanService;
import com.wudaifinance.message.service.EmailDispatcher;
import com.wudaifinance.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 群发与退订。 */
class BroadcastApiTest extends ApiTest {

    @Autowired EmailDispatcher emails;
    @Autowired PlanService plans;

    @Test
    void broadcastEmailsOnlySubscribersAndUnsubscribeWorks() throws Exception {
        String admin = admin(), sub = user("subscriber");
        user("silent");
        as(sub, json(put("/api/auth/me"), "{\"displayName\":\"subscriber\",\"timeZone\":\"UTC\",\"digestOptIn\":true}")).andExpect(jsonPath("$.digestOptIn").value(true));
        MAIL.purgeEmailFromAllMailboxes();
        String body = "{\"title\":\"周报\",\"body\":\"内容\",\"proOnly\":false,\"email\":true}";
        as(admin, json(post("/api/admin/broadcasts"), body)).andExpect(jsonPath("$.recipients").value(3));
        emails.sendPending();
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        Matcher link = Pattern.compile("unsubscribe\\?token=(\\w+)").matcher(MAIL.getReceivedMessages()[0].getContent().toString());
        assertThat(link.find()).isTrue();
        mvc.perform(json(post("/api/auth/unsubscribe"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isNoContent());
        as(sub, get("/api/auth/me")).andExpect(jsonPath("$.digestOptIn").value(false));
        plans.change(idOf("silent"), Plan.PRO, Instant.parse("2099-01-01T00:00:00Z"), 0);
        as(admin, json(post("/api/admin/broadcasts"), body.replace("\"proOnly\":false", "\"proOnly\":true"))).andExpect(jsonPath("$.recipients").value(1));
    }
}
