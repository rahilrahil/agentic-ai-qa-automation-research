package com.raheel.agenticqa.core.browser;

import org.openqa.selenium.remote.http.ClientConfig;
import org.openqa.selenium.remote.http.Contents;
import org.openqa.selenium.remote.http.HttpClient;
import org.openqa.selenium.remote.http.HttpRequest;
import org.openqa.selenium.remote.http.HttpResponse;
import org.openqa.selenium.remote.http.WebSocket;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Selenium HttpClient backed by java.net.HttpURLConnection.
 *
 * JDK 17+ on this Windows 11 build has a broken NIO Selector stack: PipeImpl uses
 * AF_UNIX (Unix domain sockets) for its internal wakeup, and AF_UNIX is broken on
 * Windows 11 build 28000. The default JdkHttpClient creates a Selector in its
 * constructor, so ChromeDriver cannot start. HttpURLConnection uses blocking
 * java.net.Socket (not NIO) and has no Selector dependency, so it works where
 * JdkHttpClient fails. Revert this file and the one-line hook in DriverFactory once
 * the OS-level AF_UNIX regression is resolved.
 */
final class UrlConnectionHttpClient implements HttpClient {

    private final URL baseUrl;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    UrlConnectionHttpClient(ClientConfig config) {
        this.baseUrl = config.baseUrl();
        this.connectTimeoutMs = (int) config.connectionTimeout().toMillis();
        this.readTimeoutMs = (int) config.readTimeout().toMillis();
    }

    @Override
    public HttpResponse execute(HttpRequest request) {
        try {
            URL url = new URL(baseUrl, request.getUri());
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(connectTimeoutMs);
            conn.setReadTimeout(readTimeoutMs);
            conn.setRequestMethod(request.getMethod().name());
            boolean hasBody = switch (request.getMethod()) {
                case POST, PUT, PATCH -> true;
                default -> false;
            };
            conn.setDoOutput(hasBody);

            for (String name : request.getHeaderNames()) {
                conn.setRequestProperty(name, request.getHeader(name));
            }

            if (hasBody) {
                byte[] body = Contents.bytes(request.getContent());
                if (body != null && body.length > 0) {
                    conn.setFixedLengthStreamingMode(body.length);
                    try (OutputStream out = conn.getOutputStream()) {
                        out.write(body);
                    }
                }
            }

            int status = conn.getResponseCode();
            HttpResponse response = new HttpResponse();
            response.setStatus(status);

            conn.getHeaderFields().forEach((name, values) -> {
                if (name != null && values != null) {
                    for (String value : values) {
                        response.addHeader(name, value);
                    }
                }
            });

            InputStream stream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            byte[] responseBody = stream == null ? new byte[0] : stream.readAllBytes();
            if (stream != null) {
                stream.close();
            }
            response.setContent(Contents.bytes(responseBody));
            return response;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public WebSocket openSocket(HttpRequest request, WebSocket.Listener listener) {
        // WebSocket (CDP / BiDi) is not needed for standard WebDriver research scenarios.
        throw new UnsupportedOperationException(
                "WebSocket is not supported by UrlConnectionHttpClient; CDP is not required for pilot scenarios.");
    }

    @Override
    public void close() {
        // HttpURLConnection connections are not persistent; nothing to release.
    }

    /** Factory registered inline in DriverFactory; not wired via ServiceLoader. */
    static final class Factory implements HttpClient.Factory {
        @Override
        public HttpClient createClient(ClientConfig config) {
            return new UrlConnectionHttpClient(config);
        }
    }
}
