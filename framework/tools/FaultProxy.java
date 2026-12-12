import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Environment fault-injection proxy for the confirmatory study (single-file launch:
 * {@code java tools/FaultProxy.java <listenPort> <targetBaseUrl> <rulesFile>}).
 *
 * <p>Environment and timing faults are properties of the network path, not of application source, so
 * they are injected between the browser and the application. The application itself is never modified
 * and the independent oracle talks to the application directly, bypassing this proxy.
 *
 * <p>Rules file (properties): rule.N.path (regex on path+query), rule.N.method (optional),
 * rule.N.action = PASS | DELAY | STATUS | DROP, rule.N.delayMs, rule.N.status, rule.N.body,
 * rule.N.activeSeconds (rule applies only within this many seconds after arming; 0 = always),
 * rule.N.afterSeconds (rule starts this many seconds after arming). Requests to /__fault/arm reset the
 * clock and return 204; the first matching rule wins.
 */
public final class FaultProxy {
    private record Rule(Pattern path, String method, String action, long delayMs, int status, String body,
                        long activeSeconds, long afterSeconds) { }

    private static final Set<String> SKIP_REQUEST = Set.of("host", "connection", "content-length", "accept-encoding",
            "transfer-encoding", "upgrade", "expect");
    private static final Set<String> SKIP_RESPONSE = Set.of("connection", "content-length", "transfer-encoding",
            "content-encoding", "keep-alive");
    private static volatile long armedAtMillis = System.currentTimeMillis();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(args[0]);
        String target = args[1].endsWith("/") ? args[1].substring(0, args[1].length() - 1) : args[1];
        List<Rule> rules = loadRules(Path.of(args[2]));
        HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/", exchange -> handle(exchange, client, target, rules));
        server.start();
        System.out.println("FaultProxy listening on " + port + " -> " + target + " with " + rules.size() + " rule(s)");
    }

    private static List<Rule> loadRules(Path file) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) { p.load(in); }
        List<Rule> rules = new ArrayList<>();
        for (int i = 1; p.getProperty("rule." + i + ".path") != null; i++) {
            String k = "rule." + i + ".";
            rules.add(new Rule(Pattern.compile(p.getProperty(k + "path")), p.getProperty(k + "method", ""),
                    p.getProperty(k + "action", "PASS").toUpperCase(),
                    Long.parseLong(p.getProperty(k + "delayMs", "0")), Integer.parseInt(p.getProperty(k + "status", "503")),
                    p.getProperty(k + "body", ""), Long.parseLong(p.getProperty(k + "activeSeconds", "0")),
                    Long.parseLong(p.getProperty(k + "afterSeconds", "0"))));
        }
        return rules;
    }

    private static void handle(HttpExchange exchange, HttpClient client, String target, List<Rule> rules) throws IOException {
        try {
            String pathQuery = exchange.getRequestURI().getRawPath()
                    + (exchange.getRequestURI().getRawQuery() == null ? "" : "?" + exchange.getRequestURI().getRawQuery());
            if (pathQuery.equals("/__fault/arm")) {
                armedAtMillis = System.currentTimeMillis();
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            long elapsed = (System.currentTimeMillis() - armedAtMillis) / 1000;
            Rule applied = null;
            for (Rule rule : rules) {
                if (!rule.path().matcher(pathQuery).find()) continue;
                if (!rule.method().isEmpty() && !rule.method().equalsIgnoreCase(exchange.getRequestMethod())) continue;
                if (elapsed < rule.afterSeconds()) continue;
                if (rule.activeSeconds() > 0 && elapsed >= rule.afterSeconds() + rule.activeSeconds()) continue;
                applied = rule;
                break;
            }
            if (applied != null && applied.action().equals("STATUS")) {
                byte[] body = applied.body().getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(applied.status(), body.length == 0 ? -1 : body.length);
                if (body.length > 0) try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
                return;
            }
            if (applied != null && applied.action().equals("DROP")) {
                exchange.close();
                return;
            }
            if (applied != null && applied.action().equals("DELAY")) {
                try { Thread.sleep(applied.delayMs()); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            byte[] requestBody = exchange.getRequestBody().readAllBytes();
            HttpRequest.Builder upstream = HttpRequest.newBuilder(URI.create(target + pathQuery))
                    .timeout(Duration.ofSeconds(120))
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
            exchange.sendResponseHeaders(response.statusCode(), body.length == 0 ? -1 : body.length);
            if (body.length > 0) try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
        } catch (IOException | InterruptedException | RuntimeException failure) {
            try { exchange.sendResponseHeaders(502, -1); } catch (IOException ignored) { }
        } finally {
            exchange.close();
        }
    }
}
