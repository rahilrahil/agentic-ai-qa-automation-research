package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;

/**
 * Single-call diagnosis client for the confirmatory study.
 *
 * <p>Invariants: one model call per scenario run; the exact model text is returned for storage; any
 * provider failure after bounded retries raises {@link ProviderFailureException} instead of being
 * folded into an abstention (the pilot's HTTP 429 outage was recorded as passing runs for that
 * reason). A syntactically invalid model answer is a legitimate observation of model behaviour and is
 * returned as an empty diagnosis with the raw text preserved.
 */
public final class ConfirmatoryAiClient {
    private static final URI RESPONSES = URI.create("https://api.openai.com/v1/responses");
    /** Provider error codes that no retry can clear; the whole study halts on these. */
    private static final Set<String> FATAL_CODES = Set.of("insufficient_quota", "credit_balance_exhausted",
            "invalid_api_key", "billing_hard_limit_reached", "account_deactivated");
    private static final long[] BACKOFF_MILLIS = {5_000, 15_000, 45_000};

    private final AiConfiguration configuration;
    private final ObjectMapper mapper = new ObjectMapper();
    private volatile HttpClient httpClient;

    public ConfirmatoryAiClient(AiConfiguration configuration) {
        this.configuration = configuration;
    }

    /** Result of one diagnosis call; {@code diagnosis} is empty when the model answer was invalid. */
    public record Result(Optional<StoredDiagnosis> diagnosis, String rawOutput, long inputTokens,
                         long outputTokens, long latencyMillis, String invalidReason) { }

    /** Minimal call proving the provider accepts the locked model and key before any run starts. */
    public void preflight() {
        ObjectNode request = baseRequest("Reply with the single word OK.");
        request.put("max_output_tokens", 64);
        post(request.toString());
    }

    public Result diagnose(String evidenceText, List<CandidateAction> menu) {
        StringBuilder candidates = new StringBuilder();
        for (CandidateAction action : menu) {
            candidates.append(action.id()).append(": ").append(action.description()).append('\n');
        }
        String prompt = ConfirmatoryPrompt.SYSTEM + "\n\nCANDIDATE ACTIONS:\n" + candidates
                + "\nPERMITTED EVIDENCE:\n" + evidenceText;
        ObjectNode request = baseRequest(prompt);
        long started = System.nanoTime();
        JsonNode response = post(request.toString());
        long latency = Duration.ofNanos(System.nanoTime() - started).toMillis();
        String raw = extractText(response);
        long in = response.path("usage").path("input_tokens").asLong(0);
        long out = response.path("usage").path("output_tokens").asLong(0);
        try {
            return new Result(Optional.of(parse(raw, menu, in, out)), raw, in, out, latency, "");
        } catch (IllegalArgumentException invalid) {
            return new Result(Optional.empty(), raw, in, out, latency, invalid.getMessage());
        }
    }

    private ObjectNode baseRequest(String text) {
        ObjectNode request = mapper.createObjectNode();
        request.put("model", configuration.model());
        request.putObject("reasoning").put("effort", configuration.reasoningEffort());
        ArrayNode content = request.putArray("input").addObject().put("role", "user").putArray("content");
        content.addObject().put("type", "input_text").put("text", text);
        return request;
    }

    StoredDiagnosis parse(String raw, List<CandidateAction> menu, long in, long out) {
        try {
            String json = raw.trim();
            int first = json.indexOf('{');
            int last = json.lastIndexOf('}');
            if (first < 0 || last <= first) throw new IllegalArgumentException("no JSON object in model output");
            JsonNode root = mapper.readTree(json.substring(first, last + 1));
            FailureCategory primary = FailureCategory.valueOf(text(root, "primaryCause").toUpperCase(Locale.ROOT));
            JsonNode alt = root.get("alternatives");
            if (alt == null || !alt.isArray() || alt.size() > 2) {
                throw new IllegalArgumentException("alternatives must be an array of at most two values");
            }
            List<FailureCategory> alternatives = new ArrayList<>();
            for (JsonNode value : alt) alternatives.add(FailureCategory.valueOf(value.asText().toUpperCase(Locale.ROOT)));
            JsonNode confidence = root.get("confidencePercent");
            if (confidence == null || !confidence.isIntegralNumber() || confidence.intValue() < 0
                    || confidence.intValue() > 100) {
                throw new IllegalArgumentException("confidencePercent must be an integer 0-100");
            }
            String action = text(root, "proposedAction");
            boolean known = StoredDiagnosis.NO_ACTION.equals(action)
                    || menu.stream().anyMatch(candidate -> candidate.id().equals(action));
            if (!known) throw new IllegalArgumentException("proposedAction is not a listed id");
            return new StoredDiagnosis(primary, alternatives, confidence.intValue(), action,
                    text(root, "evidenceReason"), raw, ConfirmatoryPrompt.sha256(), configuration.model(), in, out);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalArgumentException(exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage());
        }
    }

    private static String text(JsonNode root, String field) {
        JsonNode value = root.get(field);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.asText().trim();
    }

    private String extractText(JsonNode response) {
        for (JsonNode output : response.path("output")) {
            for (JsonNode content : output.path("content")) {
                if ("output_text".equals(content.path("type").asText()) && content.path("text").isTextual()) {
                    return content.path("text").asText();
                }
            }
        }
        return "";
    }

    /** POSTs with bounded retries; throws ProviderFailureException on any non-recoverable outcome. */
    private JsonNode post(String requestJson) {
        String lastCode = "no-attempt";
        for (int attempt = 0; attempt <= BACKOFF_MILLIS.length; attempt++) {
            try {
                int[] status = new int[1];
                String body = send(requestJson, status);
                if (status[0] >= 200 && status[0] < 300) {
                    if (body.length() > configuration.maxResponseBytes()) {
                        throw new ProviderFailureException("response-too-large", false);
                    }
                    return mapper.readTree(body);
                }
                String providerCode = errorCode(body);
                lastCode = "http-" + status[0] + (providerCode.isEmpty() ? "" : ":" + providerCode);
                if (FATAL_CODES.contains(providerCode) || status[0] == 401 || status[0] == 403) {
                    throw new ProviderFailureException(lastCode, true);
                }
                if (status[0] != 429 && status[0] < 500) {
                    throw new ProviderFailureException(lastCode, false);
                }
            } catch (IOException exception) {
                lastCode = "request-failed-" + exception.getClass().getSimpleName();
            }
            if (attempt < BACKOFF_MILLIS.length) sleep(BACKOFF_MILLIS[attempt]);
        }
        throw new ProviderFailureException(lastCode, false);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ProviderFailureException("interrupted", true);
        }
    }

    private String errorCode(String body) {
        try {
            JsonNode code = mapper.readTree(body).path("error").path("code");
            return code.isTextual() ? code.asText().toLowerCase(Locale.ROOT) : "";
        } catch (IOException | RuntimeException ignored) {
            return "";
        }
    }

    private String send(String requestJson, int[] status) throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder(RESPONSES)
                    .timeout(Duration.ofSeconds(Math.max(30, configuration.requestTimeoutSeconds())))
                    .header("Authorization", "Bearer " + configuration.apiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson)).build();
            HttpResponse<String> response = client().send(request, HttpResponse.BodyHandlers.ofString());
            status[0] = response.statusCode();
            return response.body();
        } catch (SSLHandshakeException | IllegalStateException transportUnavailable) {
            // The managed JDK on this Windows host can fail the HttpClient handshake, or fail to create its
            // selector (AF_UNIX loopback blocked), while URLConnection works. The request body is identical.
            return sendWithUrlConnection(requestJson, status);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ProviderFailureException("interrupted", true);
        }
    }

    private String sendWithUrlConnection(String requestJson, int[] status) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(RESPONSES.toString()).openConnection();
        try {
            connection.setConnectTimeout(30_000);
            connection.setReadTimeout(Math.max(30, configuration.requestTimeoutSeconds()) * 1000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + configuration.apiKey());
            connection.setRequestProperty("Content-Type", "application/json");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(requestJson.getBytes(StandardCharsets.UTF_8));
            }
            status[0] = connection.getResponseCode();
            try (InputStream stream = status[0] >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private HttpClient client() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    try {
                        SSLContext tls12 = SSLContext.getInstance("TLSv1.2");
                        tls12.init(null, null, null);
                        httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                                .sslContext(tls12).connectTimeout(Duration.ofSeconds(30)).build();
                    } catch (Exception exception) {
                        throw new IllegalStateException("Unable to initialise the TLS 1.2 API client", exception);
                    }
                }
            }
        }
        return httpClient;
    }
}
