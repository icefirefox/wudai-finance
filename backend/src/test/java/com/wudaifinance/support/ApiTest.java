package com.wudaifinance.support;

import com.wudaifinance.account.service.AdminUserService;
import com.wudaifinance.ai.client.LlmClient;
import com.wudaifinance.market.service.MarketService;
import com.wudaifinance.news.model.ArticleInsight;
import com.wudaifinance.news.model.Sentiment;
import com.wudaifinance.research.model.ResearchDraft;
import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.context.annotation.Import;

/** 接口测试的公共部分：数据库为真实 PostgreSQL，邮件由内存 SMTP 接收，模型为替身。 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTest.FakeModel.class)
public abstract class ApiTest {

    @RegisterExtension
    protected static final GreenMailExtension MAIL = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withDisabledAuthentication());

    protected static final String PASSWORD = "correct-horse-battery";

    @TestConfiguration
    protected static class FakeModel {
        public static volatile boolean failing;
        public static volatile String lastPrompt;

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

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected MarketService market;
    @Autowired protected AdminUserService admins;

    @BeforeEach
    void clean() {
        jdbc.execute("truncate app_user, instrument, article, email_token cascade");
        FakeModel.failing = false;
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected ResultActions as(String token, MockHttpServletRequestBuilder b) throws Exception {
        return mvc.perform(b.header("Authorization", "Bearer " + token));
    }

    protected void register(String email, String ip) throws Exception {
        mvc.perform(json(post("/api/auth/register"), """
                {"email":"%s","password":"%s","displayName":"测试","timeZone":"Pacific/Auckland"}""".formatted(email, PASSWORD))
                .with(r -> { r.setRemoteAddr(ip); return r; })).andExpect(status().isCreated());
    }

    protected String login(String email) throws Exception {
        String body = mvc.perform(json(post("/api/auth/login"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected String user(String name) throws Exception {
        String email = name + "." + System.nanoTime() + "@example.com";
        register(email, name + System.nanoTime());
        jdbc.update("update app_user set email_verified = true, display_name = ? where email = ?", name, email);
        return login(email);
    }

    protected long idOf(String name) {
        return jdbc.queryForObject("select id from app_user where display_name = ?", Long.class, name);
    }

    protected String admin() throws Exception {
        String token = user("admin");
        admins.grantAdmin(jdbc.queryForObject("select email from app_user where display_name = 'admin'", String.class));
        return token;
    }
}
