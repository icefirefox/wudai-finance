package com.wudaifinance.market.client;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.config.MarketProperties;
import com.wudaifinance.market.entity.Instrument;
import com.wudaifinance.support.StubServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import java.io.IOException;
import java.time.Duration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TwelveDataProviderTest {
    private StubServer server;

    @BeforeEach
    void start() throws IOException {
        server = new StubServer();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    private TwelveDataProvider twelveData() {
        var market = new MarketProperties("twelvedata", "secret-key", server.url, Duration.ZERO);
        return new TwelveDataProvider(RestClient.builder(), market);
    }

    @Test
    void twelveDataSortsAscendingAndHidesKeyInErrors() {
        Instrument i = new Instrument();
        i.setSymbol("BRK/B");
        i.setExchange("NYSE");
        server.reply = """
                {"meta":{"symbol":"BRK/B"},"status":"ok","values":[
                 {"datetime":"2026-12-22","open":"2","high":"3","low":"1","close":"2.5","volume":"100"},
                 {"datetime":"2026-12-21","open":"1","high":"2","low":"1","close":"2","volume":""}]}""";
        assertThat(twelveData().fetchDaily(i)).extracting(Bar::close).containsExactly(2.0, 2.5);
        assertThat(server.query).contains("symbol=BRK%2FB").contains("exchange=NYSE").contains("interval=1day");
        server.reply = "{\"code\":401,\"message\":\"bad key\",\"status\":\"error\"}";
        assertThatThrownBy(() -> twelveData().fetchDaily(i)).hasMessageContaining("bad key");
        server.close();
        assertThatThrownBy(() -> twelveData().fetchDaily(i)).satisfies(e -> assertThat(e.getMessage()).doesNotContain("secret-key"));
    }
}
