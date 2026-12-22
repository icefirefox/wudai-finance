package com.wudaifinance.support;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 本机假服务：返回预设内容并记录收到的请求，用来核对外部接口，不访问真实服务。 */
public class StubServer implements AutoCloseable {
    private final HttpServer server;
    public final String url;
    public volatile String reply;
    public volatile String request;
    public volatile String query;

    public StubServer() throws IOException {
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

    @Override
    public void close() {
        server.stop(0);
    }
}
