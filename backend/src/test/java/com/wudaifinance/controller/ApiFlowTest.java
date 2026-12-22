package com.wudaifinance.controller;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;
import com.wudaifinance.model.enums.Plan;
import com.wudaifinance.client.llm.LlmClient;
import com.wudaifinance.model.ai.ArticleInsight;
import com.wudaifinance.model.ai.ResearchDraft;
import com.wudaifinance.model.enums.Sentiment;
import com.wudaifinance.service.*;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 通过真实接口走完主要业务流程；数据库为真实 PostgreSQL，邮件由内存 SMTP 接收，模型为替身。 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowTest {

    @RegisterExtension
    static final GreenMailExtension MAIL = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withDisabledAuthentication());

    static final String PASSWORD = "correct-horse-battery";

    @TestConfiguration
    static class FakeModel {
        static volatile boolean failing;
        static volatile String lastPrompt;

        @Bean
        LlmClient fakeLlm() {
            return new LlmClient() {
                @Override
                public String id() {
                    return "fake";
                }

                @Override
                public <T> T complete(String system, String prompt, Class<T> type, boolean simple) {
                    lastPrompt = prompt;
                    if (failing) throw new IllegalStateException("模型故障");
                    return type.cast(type == ArticleInsight.class
                            ? new ArticleInsight("摘要", Sentiment.POSITIVE, 9, List.of("AAA", "bad symbol"))
                            : new ResearchDraft("模型草稿", List.of(1, 99)));
                }
            };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired TaskRunner runner;
    @Autowired MessageService messages;
    @Autowired PlanService plans;
    @Autowired MarketService market;
    @Autowired AdminUserService admins;
    @Autowired ArticleSummarizer summarizer;

    @BeforeEach
    void clean() {
        jdbc.execute("truncate app_user, instrument, article, email_token cascade");
        FakeModel.failing = false;
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private ResultActions as(String token, MockHttpServletRequestBuilder b) throws Exception {
        return mvc.perform(b.header("Authorization", "Bearer " + token));
    }

    private void register(String email, String ip) throws Exception {
        mvc.perform(json(post("/api/auth/register"), """
                {"email":"%s","password":"%s","displayName":"测试","timeZone":"Pacific/Auckland"}""".formatted(email, PASSWORD))
                .with(r -> { r.setRemoteAddr(ip); return r; })).andExpect(status().isCreated());
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(json(post("/api/auth/login"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private String user(String name) throws Exception {
        String email = name + "." + System.nanoTime() + "@example.com";
        register(email, name + System.nanoTime());
        jdbc.update("update app_user set email_verified = true, display_name = ? where email = ?", name, email);
        return login(email);
    }

    private long idOf(String name) {
        return jdbc.queryForObject("select id from app_user where display_name = ?", Long.class, name);
    }

    private String admin() throws Exception {
        String token = user("admin");
        admins.grantAdmin(jdbc.queryForObject("select email from app_user where display_name = 'admin'", String.class));
        return token;
    }

    private static String task(boolean email, boolean inbox) {
        return """
                {"title":"每日关注","question":"最近走势如何？","frequency":"DAILY","runTime":"09:00","timeZone":"Pacific/Auckland",
                 "viaEmail":%s,"viaInbox":%s}""".formatted(email, inbox);
    }

    @Test
    void registrationVerificationAndLogin() throws Exception {
        MAIL.purgeEmailFromAllMailboxes();
        String email = "New." + System.nanoTime() + "@Example.com";
        register(email, "ip-" + email);
        MimeMessage mail = MAIL.getReceivedMessages()[0];
        Matcher link = Pattern.compile("verify\\?token=(\\w+)").matcher(mail.getContent().toString());
        assertThat(link.find()).isTrue();
        String token = login(email.toUpperCase());
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.taskQuota").value(10)).andExpect(jsonPath("$.roles", contains("USER")));
        mvc.perform(json(post("/api/auth/verify"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isNoContent());
        mvc.perform(json(post("/api/auth/verify"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isBadRequest());
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.emailVerified").value(true));
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"x\",\"timeZone\":\"UTC\"}"
                .formatted(email, PASSWORD))).andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"bad\",\"password\":\"short\",\"displayName\":\"\",\"timeZone\":\"UTC\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists()).andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginIsRateLimited() throws Exception {
        String body = "{\"email\":\"nobody%d@example.com\",\"password\":\"wrong-password\"}".formatted(System.nanoTime());
        for (int i = 0; i < 10; i++) mvc.perform(json(post("/api/auth/login"), body)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), body)).andExpect(status().isTooManyRequests());
    }

    @Test
    void permissionsAndStaticPages() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/config")).andExpect(status().isOk());
        String token = user("plain");
        for (String path : List.of("/api/admin/questions", "/api/admin/users", "/api/admin/sources", "/api/admin/roles")) {
            as(token, get(path)).andExpect(status().isForbidden());
        }
        as(token, json(post("/api/admin/broadcasts"), "{\"title\":\"t\",\"body\":\"b\",\"proOnly\":false,\"email\":false}")).andExpect(status().isForbidden());
        // 停用后旧令牌立即失效
        jdbc.update("update app_user set enabled = false where display_name = 'plain'");
        as(token, get("/api/tasks")).andExpect(status().isUnauthorized());
    }

    @Test
    void editorCanWorkButNotManageUsers() throws Exception {
        String admin = admin(), editor = user("editor");
        as(admin, json(put("/api/admin/users/{id}/roles", idOf("editor")), "{\"roleCodes\":[\"USER\",\"EDITOR\"]}")).andExpect(status().isOk());
        as(editor, get("/api/admin/questions")).andExpect(status().isOk());
        as(editor, get("/api/admin/users")).andExpect(status().isForbidden());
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
        messages.sendPending();
        messages.sendPending();
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        assertThat(MAIL.getReceivedMessages()[0].getSubject()).isEqualTo("每日关注");
        assertThat(FakeModel.lastPrompt).contains("甲公司", "最近走势如何？", "RSI(14)");
        as(token, get("/api/messages")).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].body", containsString("模型草稿"))).andExpect(jsonPath("$.items[0].emailStatus").value("SENT"));
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.unreadMessages").value(1));
        as(user("stranger"), post("/api/messages/{id}/read", jdbc.queryForObject("select id from message", Long.class)));
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.unreadMessages").value(1));
        as(token, post("/api/messages/read-all")).andExpect(status().isNoContent());
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.unreadMessages").value(0));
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
        messages.sendPending();
        assertThat(jdbc.queryForObject("select email_status from message", String.class)).isEqualTo("PENDING");
        MAIL.start();
        jdbc.update("update message set email_next_attempt = now()");
        messages.sendPending();
        assertThat(jdbc.queryForObject("select email_status || email_attempts from message", String.class)).isEqualTo("SENT2");
    }

    @Test
    void questionIsAnsweredByEditorNotAutomatically() throws Exception {
        String admin = admin(), token = user("asker");
        for (int i = 0; i < 3; i++) as(token, json(post("/api/questions"), "{\"content\":\"示例问题\"}")).andExpect(status().isCreated());
        as(token, json(post("/api/questions"), "{\"content\":\"示例问题\"}")).andExpect(status().isTooManyRequests());
        String queue = as(admin, get("/api/admin/questions")).andExpect(jsonPath("$.totalElements").value(3)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(queue, "$.items[0].id");
        as(admin, post("/api/admin/questions/{id}/draft", id)).andExpect(jsonPath("$.draft", containsString("模型草稿")));
        as(token, get("/api/questions")).andExpect(jsonPath("$.items[2].status").value("OPEN")).andExpect(jsonPath("$.items[2].answer").value(nullValue()));
        String answer = "{\"answer\":\"人工整理的回复\",\"email\":false}";
        as(admin, json(post("/api/admin/questions/{id}/answer", id), answer)).andExpect(status().isNoContent());
        as(admin, json(post("/api/admin/questions/{id}/answer", id), answer)).andExpect(status().isConflict());
        as(token, get("/api/questions")).andExpect(jsonPath("$.items[2].answer").value("人工整理的回复"));
        as(token, get("/api/messages")).andExpect(jsonPath("$.items[0].kind").value("ANSWER"));
    }

    @Test
    void broadcastEmailsOnlySubscribersAndUnsubscribeWorks() throws Exception {
        String admin = admin(), sub = user("subscriber");
        user("silent");
        as(sub, json(put("/api/auth/me"), "{\"displayName\":\"subscriber\",\"timeZone\":\"UTC\",\"digestOptIn\":true}")).andExpect(jsonPath("$.digestOptIn").value(true));
        MAIL.purgeEmailFromAllMailboxes();
        String body = "{\"title\":\"周报\",\"body\":\"内容\",\"proOnly\":false,\"email\":true}";
        as(admin, json(post("/api/admin/broadcasts"), body)).andExpect(jsonPath("$.recipients").value(3));
        messages.sendPending();
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        Matcher link = Pattern.compile("unsubscribe\\?token=(\\w+)").matcher(MAIL.getReceivedMessages()[0].getContent().toString());
        assertThat(link.find()).isTrue();
        mvc.perform(json(post("/api/auth/unsubscribe"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isNoContent());
        as(sub, get("/api/auth/me")).andExpect(jsonPath("$.digestOptIn").value(false));
        plans.change(idOf("silent"), Plan.PRO, Instant.parse("2099-01-01T00:00:00Z"), 0);
        as(admin, json(post("/api/admin/broadcasts"), body.replace("\"proOnly\":false", "\"proOnly\":true"))).andExpect(jsonPath("$.recipients").value(1));
    }

    @Test
    void marketAndArticles() throws Exception {
        String token = user("viewer");
        market.add("aaa", "", "甲公司", "USD");
        long id = jdbc.queryForObject("select id from instrument", Long.class);
        as(token, put("/api/instruments/{id}/watch", id)).andExpect(status().isNoContent());
        as(token, get("/api/instruments")).andExpect(jsonPath("$[0].symbol").value("AAA")).andExpect(jsonPath("$[0].watched").value(true))
                .andExpect(jsonPath("$[0].spark", hasSize(30)));
        as(token, get("/api/instruments/{id}/analysis", id)).andExpect(jsonPath("$.bars", hasSize(500)))
                .andExpect(jsonPath("$.lines.ma20", hasSize(500))).andExpect(jsonPath("$.signals", hasSize(7)));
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
