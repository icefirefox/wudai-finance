package com.wudaifinance.client.feed;

import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import com.wudaifinance.config.properties.AppProperties;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** 下载并解析 RSS / Atom。 */
@Component
public class FeedClient {

    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private final String userAgent;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    public FeedClient(AppProperties props) {
        this.userAgent = props.feed().userAgent();
    }

    public SyndFeed fetch(String url) throws IOException, InterruptedException, FeedException {
        URI uri = URI.create(url);
        if (userAgent.isBlank() && uri.getHost().endsWith("sec.gov")) {
            throw new IOException("SEC 要求声明公司名和联系邮箱，请先配置 WUDAI_FEED_USER_AGENT");
        }
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
                .header("User-Agent", userAgent.isBlank() ? "WudaiFinance/0.1" : userAgent).build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream in = response.body()) {
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode());
            }
            byte[] data = in.readNBytes(MAX_BYTES + 1);
            if (data.length > MAX_BYTES) {
                throw new IOException("内容超过 5MB");
            }
            return parse(data);
        }
    }

    public static SyndFeed parse(byte[] xml) throws IOException, FeedException {
        return new SyndFeedInput().build(new XmlReader(new ByteArrayInputStream(xml)));
    }
}
