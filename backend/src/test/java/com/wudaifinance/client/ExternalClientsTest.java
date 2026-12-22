package com.wudaifinance.client;

import com.rometools.rome.feed.synd.SyndFeed;
import com.wudaifinance.client.feed.FeedClient;
import com.wudaifinance.client.llm.ClaudeLlmClient;
import com.wudaifinance.client.llm.LlmClient;
import com.wudaifinance.client.llm.OpenAiCompatibleLlmClient;
import com.wudaifinance.client.market.TwelveDataProvider;
import com.wudaifinance.config.properties.AiProperties;
import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.entity.Instrument;
import com.wudaifinance.model.Bar;
import com.wudaifinance.model.ai.ResearchDraft;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 用本机假服务核对各外部接口的请求与解析，不访问真实服务。 */
class ExternalClientsTest {

    private HttpServer server;
    private String url;
    private volatile String reply;
    private volatile String request;
    private volatile String query;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            request = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            query = ex.getRequestURI().toString();
            byte[] out = reply.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private AiProperties ai(String id, String baseUrl) {
        return new AiProperties(id, List.of(), Map.of(id, new AiProperties.Model(true, baseUrl, "test-key", "test-model")), 10);
    }

    private static final String DRAFT = "{\\\"body\\\":\\\"正文 {x}\\\",\\\"sources\\\":[1,2]}";

    @Test
    void claude() {
        LlmClient client = new ClaudeLlmClient(ai("claude", url));
        reply = """
                {"id":"msg_1","type":"message","role":"assistant","model":"test-model","content":[{"type":"text","text":"%s"}],
                 "stop_reason":"end_turn","stop_sequence":null,"usage":{"input_tokens":1,"output_tokens":1}}""".formatted(DRAFT);
        assertThat(client.complete("系统", "问题 {x}", ResearchDraft.class, true)).isEqualTo(new ResearchDraft("正文 {x}", List.of(1, 2)));
        assertThat(request).contains("\"fallbacks\":\"default\"", "\"effort\":\"low\"", "json_schema", "\"additionalProperties\":false").doesNotContain("temperature", "$schema", "int32");
        reply = reply.replace("end_turn", "refusal");
        assertThatThrownBy(() -> client.complete("系统", "问题", ResearchDraft.class, false)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void openAiCompatible() {
        LlmClient client = new OpenAiCompatibleLlmClient(ai("openai-compatible", url + "/v1"));
        reply = """
                {"id":"c1","object":"chat.completion","created":1,"model":"test-model","choices":[{"index":0,"finish_reason":"stop","logprobs":null,
                 "message":{"role":"assistant","refusal":null,"content":"%s"}}],"usage":{"prompt_tokens":1,"completion_tokens":1,"total_tokens":2}}""".formatted(DRAFT);
        assertThat(client.complete("系统", "问题 {x}", ResearchDraft.class, true)).isEqualTo(new ResearchDraft("正文 {x}", List.of(1, 2)));
        assertThat(query).isEqualTo("/v1/chat/completions");
        assertThat(request).contains("问题 {x}");
    }

    private TwelveDataProvider twelveData() {
        var market = new AppProperties.Market("twelvedata", "secret-key", url, Duration.ZERO);
        return new TwelveDataProvider(RestClient.builder(), new AppProperties(url, "", false, null, market, null));
    }

    @Test
    void twelveDataSortsAscendingAndHidesKeyInErrors() {
        Instrument i = new Instrument();
        i.setSymbol("BRK/B");
        i.setExchange("NYSE");
        reply = """
                {"meta":{"symbol":"BRK/B"},"status":"ok","values":[
                 {"datetime":"2026-12-22","open":"2","high":"3","low":"1","close":"2.5","volume":"100"},
                 {"datetime":"2026-12-21","open":"1","high":"2","low":"1","close":"2","volume":""}]}""";
        assertThat(twelveData().fetchDaily(i)).extracting(Bar::close).containsExactly(2.0, 2.5);
        assertThat(query).contains("symbol=BRK%2FB").contains("exchange=NYSE").contains("interval=1day");
        reply = "{\"code\":401,\"message\":\"bad key\",\"status\":\"error\"}";
        assertThatThrownBy(() -> twelveData().fetchDaily(i)).hasMessageContaining("bad key");
        server.stop(0);
        assertThatThrownBy(() -> twelveData().fetchDaily(i)).satisfies(e -> assertThat(e.getMessage()).doesNotContain("secret-key"));
    }

    @Test
    void feedsParseAndRejectDoctype() throws Exception {
        SyndFeed atom = FeedClient.parse("""
                <?xml version="1.0" encoding="UTF-8"?><feed xmlns="http://www.w3.org/2005/Atom"><title>t</title>
                <entry><title>S-1 - EXAMPLE CORP (Filer)</title><link rel="alternate" href="https://www.sec.gov/x-index.htm"/>
                <summary type="html">&lt;b&gt;Filed:&lt;/b&gt; 2026-12-22</summary><updated>2026-12-22T10:00:00-05:00</updated><id>1</id></entry></feed>"""
                .getBytes(StandardCharsets.UTF_8));
        assertThat(atom.getEntries().getFirst().getLink()).isEqualTo("https://www.sec.gov/x-index.htm");
        assertThatThrownBy(() -> FeedClient.parse("<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY a SYSTEM \"file:///etc/passwd\">]><rss version=\"2.0\"><channel><title>&a;</title></channel></rss>"
                .getBytes(StandardCharsets.UTF_8))).isInstanceOf(Exception.class);
    }
}
