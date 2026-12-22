package com.wudaifinance.reminder;

import com.wudaifinance.account.service.PlanService;
import com.wudaifinance.message.service.EmailDispatcher;
import com.wudaifinance.reminder.service.TaskRunner;
import com.wudaifinance.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 提醒额度、执行与投递。 */
class ReminderApiTest extends ApiTest {

    @Autowired TaskRunner runner;
    @Autowired EmailDispatcher emails;
    @Autowired PlanService plans;

    private static String task(boolean email, boolean inbox) {
        return """
                {"title":"每日关注","question":"最近走势如何？","frequency":"DAILY","runTime":"09:00","timeZone":"Pacific/Auckland",
                 "viaEmail":%s,"viaInbox":%s}""".formatted(email, inbox);
    }

    @Test
    void freeUserIsLimitedToTenTasksEvenConcurrently() throws Exception {
        String token = user("free");
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<Callable<Integer>> calls = java.util.Collections.nCopies(20,
                    () -> as(token, json(post("/api/tasks"), task(false, true))).andReturn().getResponse().getStatus());
            List<Integer> codes = pool.invokeAll(calls).stream().map(f -> {
                try { return f.get(); } catch (Exception e) { throw new IllegalStateException(e); }
            }).toList();
            assertThat(codes).filteredOn(c -> c == 201).hasSize(10);
            assertThat(codes).filteredOn(c -> c == 403).hasSize(10);
        }
        // 暂停不释放额度
        long first = jdbc.queryForObject("select min(id) from reminder_task", Long.class);
        as(token, json(put("/api/tasks/{id}/enabled", first), "{\"enabled\":false}")).andExpect(status().isNoContent());
        as(token, json(post("/api/tasks"), task(false, true))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail", containsString("升级付费")));
    }

    @Test
    void paidUserGetsMoreAndSurplusIsPausedOnExpiry() throws Exception {
        String admin = admin(), token = user("paid");
        long id = idOf("paid");
        as(admin, json(put("/api/admin/users/{id}/plan", id), "{\"plan\":\"PRO\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"extraTaskQuota\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.taskQuota").value(15));
        for (int i = 0; i < 15; i++) as(token, json(post("/api/tasks"), task(false, true))).andExpect(status().isCreated());
        as(token, json(post("/api/tasks"), task(false, true))).andExpect(status().isForbidden());
        jdbc.update("update app_user set plan_expires_at = now() - interval '1 minute' where id = ?", id);
        plans.expirePlans();
        assertThat(jdbc.queryForObject("select count(*) from reminder_task where enabled", Integer.class)).isEqualTo(10);
        long paused = jdbc.queryForObject("select min(id) from reminder_task where not enabled", Long.class);
        as(token, json(put("/api/tasks/{id}/enabled", paused), "{\"enabled\":true}")).andExpect(status().isForbidden());
    }

    @Test
    void taskValidationAndOwnership() throws Exception {
        String owner = user("owner"), other = user("other");
        as(owner, json(post("/api/tasks"), task(false, false))).andExpect(status().isBadRequest());
        as(owner, json(post("/api/tasks"), task(false, true).replace("DAILY", "ONCE").replace("\"viaEmail\"", "\"runDate\":\"2020-01-01\",\"viaEmail\"")))
                .andExpect(status().isBadRequest());
        String body = as(owner, json(post("/api/tasks"), task(false, true))).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        as(other, delete("/api/tasks/{id}", id)).andExpect(status().isNotFound());
        as(other, json(put("/api/tasks/{id}", id), task(false, true))).andExpect(status().isNotFound());
        as(other, get("/api/tasks")).andExpect(jsonPath("$", empty()));
        as(owner, delete("/api/tasks/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void dueTaskDeliversOnceToInboxAndEmail() throws Exception {
        MAIL.purgeEmailFromAllMailboxes();
        String token = user("reader");
        MAIL.purgeEmailFromAllMailboxes();
        market.add("AAA", "", "甲公司", "USD");
        long stock = jdbc.queryForObject("select id from instrument", Long.class);
        as(token, json(post("/api/tasks"), task(true, true).replace("\"frequency\"", "\"instrumentId\":" + stock + ",\"frequency\""))).andExpect(status().isCreated());
        runner.tick();
        assertThat(jdbc.queryForObject("select count(*) from message", Integer.class)).isZero();

        // 停机三天，只补一次；两个实例同时触发也不重复
        jdbc.update("update reminder_task set next_run_at = now() - interval '3 days'");
        try (var pool = Executors.newFixedThreadPool(2)) {
            pool.invokeAll(List.of(Executors.callable(runner::tick), Executors.callable(runner::tick))).forEach(f -> {
                try { f.get(); } catch (Exception e) { throw new IllegalStateException(e); }
            });
        }
        assertThat(jdbc.queryForObject("select next_run_at > now() from reminder_task", Boolean.class)).isTrue();
        emails.sendPending();
        emails.sendPending();
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        assertThat(MAIL.getReceivedMessages()[0].getSubject()).isEqualTo("每日关注");
        assertThat(FakeModel.lastPrompt).contains("甲公司", "最近走势如何？", "RSI(14)");
        as(token, get("/api/messages")).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("模型草稿"))).andExpect(jsonPath("$.items[0].emailStatus").value("SENT"));
        as(token, get("/api/messages/unread-count")).andExpect(jsonPath("$.unread").value(1));
        as(user("stranger"), post("/api/messages/{id}/read", jdbc.queryForObject("select id from message", Long.class)));
        as(token, get("/api/messages/unread-count")).andExpect(jsonPath("$.unread").value(1));
        as(token, post("/api/messages/read-all")).andExpect(status().isNoContent());
        as(token, get("/api/messages/unread-count")).andExpect(jsonPath("$.unread").value(0));
    }

    @Test
    void fallsBackToRulesWhenModelFailsAndToInboxWhenEmailUnverified() throws Exception {
        FakeModel.failing = true;
        String token = user("unverified");
        jdbc.update("update app_user set email_verified = false");
        market.add("AAA", "", "甲公司", "USD");
        long stock = jdbc.queryForObject("select id from instrument", Long.class);
        as(token, json(post("/api/tasks"), task(true, false).replace("\"frequency\"", "\"instrumentId\":" + stock + ",\"frequency\"")));
        jdbc.update("update reminder_task set next_run_at = now()");
        runner.tick();
        as(token, get("/api/messages")).andExpect(jsonPath("$.items[0].body", allOf(containsString("RSI(14)"), containsString("不构成投资建议"))))
                .andExpect(jsonPath("$.items[0].emailStatus").value("SKIPPED"));
    }

    @Test
    void failedEmailIsRetried() throws Exception {
        String token = user("retry");
        as(token, json(post("/api/tasks"), task(true, true)));
        jdbc.update("update reminder_task set next_run_at = now()");
        runner.tick();
        MAIL.stop();
        emails.sendPending();
        assertThat(jdbc.queryForObject("select email_status from message", String.class)).isEqualTo("PENDING");
        MAIL.start();
        jdbc.update("update message set email_next_attempt = now()");
        emails.sendPending();
        assertThat(jdbc.queryForObject("select email_status || email_attempts from message", String.class)).isEqualTo("SENT2");
    }
}
