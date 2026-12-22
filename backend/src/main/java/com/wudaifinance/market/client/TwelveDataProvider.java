package com.wudaifinance.market.client;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.config.MarketProperties;
import com.wudaifinance.market.entity.Instrument;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Twelve Data 日线接口：https://twelvedata.com/docs */
@Component
public class TwelveDataProvider implements MarketDataProvider {
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Value(String datetime, String open, String high, String low, String close, String volume) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(String status, String message, List<Value> values) {}

    private final RestClient http;
    private final MarketProperties config;

    public TwelveDataProvider(RestClient.Builder builder, MarketProperties config) {
        this.config = config;
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.http = builder.baseUrl(config.twelvedataUrl()).requestFactory(factory).build();
    }

    @Override
    public String id() {
        return "twelvedata";
    }

    @Override
    public List<Bar> fetchDaily(Instrument i) {
        if (config.twelvedataKey().isBlank()) throw new IllegalStateException("未配置 TWELVEDATA_API_KEY");
        Response r;
        try {
            r = http.get().uri(b -> {
                b.path("/time_series").queryParam("symbol", "{symbol}").queryParam("interval", "1day")
                        .queryParam("outputsize", 500).queryParam("apikey", "{key}");
                if (!i.getExchange().isBlank()) b.queryParam("exchange", "{exchange}");
                return i.getExchange().isBlank() ? b.build(i.getSymbol(), config.twelvedataKey())
                        : b.build(i.getSymbol(), config.twelvedataKey(), i.getExchange());
            }).retrieve().body(Response.class);
        } catch (RestClientException e) {
            // 原始异常信息可能带有含密钥的地址，不向外传递
            throw new IllegalStateException("行情接口请求失败（" + e.getClass().getSimpleName() + "）");
        }
        if (r == null || r.values() == null || r.values().isEmpty()) {
            throw new IllegalStateException("行情接口未返回数据：" + (r == null ? "空响应" : r.message()));
        }
        return r.values().stream().map(TwelveDataProvider::toBar).sorted(Comparator.comparing(Bar::date)).toList();
    }

    private static Bar toBar(Value v) {
        long volume = v.volume() == null || v.volume().isBlank() ? 0 : (long) Double.parseDouble(v.volume());
        return new Bar(LocalDate.parse(v.datetime().substring(0, 10)), Double.parseDouble(v.open()),
                Double.parseDouble(v.high()), Double.parseDouble(v.low()), Double.parseDouble(v.close()), volume);
    }
}
