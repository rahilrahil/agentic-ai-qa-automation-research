import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Session-loss fault proxy for the confirmatory study (single-file launch:
 * {@code java SessionLossProxy.java <listenPort> <targetBaseUrl>}).
 *
 * <p>tools/FaultProxy.java rules match only on path, method and time, so they cannot express "sessions that
 * existed before the fault are no longer accepted, sessions created afterwards are". That is exactly what
 * an expired or flushed session store looks like to a client, so this proxy remembers every bearer token it
 * has seen (request headers and login responses). A request to {@code /__fault/arm} revokes all tokens
 * seen so far; from then on authenticated API calls that carry a revoked token receive 401, while tokens
 * issued by a later login are forwarded untouched. The application itself is never modified.
 */
public final class SessionLossProxy {
    private static final Set<String> SKIP_REQUEST = Set.of("host", "connection", "content-length", "accept-encoding",
            "transfer-encoding", "upgrade", "expect");
    private static final Set<String> SKIP_RESPONSE = Set.of("connection", "content-length", "transfer-encoding",
            "content-encoding", "keep-alive");
    private static final Pattern TOKEN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");
    /** Routes that identify the user. Catalogue, quantity and login routes never need a session, so they stay reachable. */
    private static final java.util.List<String> PROTECTED_PREFIXES = java.util.List.of("/rest/basket/", "/api/BasketItems",
            "/rest/order-history", "/rest/wallet", "/rest/deluxe-membership", "/api/Addresss", "/api/Cards");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();
    private static final Set<String> REVOKED = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(args[0]);
        String target = args[1].endsWith("/") ? args[1].substring(0, args[1].length() - 1) : args[1];
        HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/", exchange -> handle(exchange, client, target));
        server.start();
        System.out.println("SessionLossProxy listening on " + port + " -> " + target);
    }

    private static void handle(HttpExchange exchange, HttpClient client, String target) throws IOException {
        try {
            String path = exchange.getRequestURI().getRawPath();
            String pathQuery = path + (exchange.getRequestURI().getRawQuery() == null ? "" : "?" + exchange.getRequestURI().getRawQuery());
            if (path.equals("/__fault/arm")) {
                REVOKED.addAll(SEEN);
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            String bearer = bearerToken(exchange);
            boolean needsSession = PROTECTED_PREFIXES.stream().anyMatch(path::startsWith);
            if (bearer != null) {
                if (REVOKED.contains(bearer) && needsSession) {
                    byte[] body = "{\"error\":\"Unauthorized\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(401, body.length);
                    try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
                    return;
                }
                SEEN.add(bearer);
            }
            byte[] requestBody = exchange.getRequestBody().readAllBytes();
            HttpRequest.Builder upstream = HttpRequest.newBuilder(URI.create(target + pathQuery)).timeout(Duration.ofSeconds(120))
                    .method(exchange.getRequestMethod(), requestBody.length == 0
                            ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(requestBody));
            exchange.getRequestHeaders().forEach((name, values) -> {
                if (!SKIP_REQUEST.contains(name.toLowerCase())) values.forEach(v -> upstream.header(name, v));
            });
            upstream.header("Accept-Encoding", "identity");
            HttpResponse<byte[]> response = client.send(upstream.build(), HttpResponse.BodyHandlers.ofByteArray());
            response.headers().map().forEach((name, values) -> {
                if (!SKIP_RESPONSE.contains(name.toLowerCase()) && !name.startsWith(":")) {
                    values.forEach(v -> exchange.getResponseHeaders().add(name, v));
                }
            });
            byte[] body = response.body();
            if (path.startsWith("/rest/user/login")) {
                Matcher token = TOKEN.matcher(new String(body, StandardCharsets.UTF_8));
                if (token.find()) {
                    // A login issues a fresh session even if the signed token text equals a revoked one (same user, same second).
                    REVOKED.remove(token.group(1));
                    SEEN.add(token.group(1));
                }
            }
            exchange.sendResponseHeaders(response.statusCode(), body.length == 0 ? -1 : body.length);
            if (body.length > 0) try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
        } catch (IOException | InterruptedException | RuntimeException failure) {
            try { exchange.sendResponseHeaders(502, -1); } catch (IOException ignored) { }
        } finally {
            exchange.close();
        }
    }

    private static String bearerToken(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring(7).trim() : null;
    }
}
