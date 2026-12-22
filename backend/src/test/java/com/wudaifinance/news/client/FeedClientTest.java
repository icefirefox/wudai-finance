package com.wudaifinance.news.client;

import com.rometools.rome.feed.synd.SyndFeed;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedClientTest {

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
