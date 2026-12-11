package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.math.BigDecimal;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;

/** Minimal Responses API boundary with bounded timeout/body and safe parse-or-abstain behavior. */
public final class OpenAiResponsesClient {
    private static final URI RESPONSES_URI = URI.create("https://api.openai.com/v1/responses");
    // Lazily initialized on first actual network call so policy/disabled checks
    // that return before the send step do not require a live TLS context.
    private volatile HttpClient httpClient;
    private final SafeDiagnosisParser parser;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AiUsageLedger usageLedger;

    public OpenAiResponsesClient() {
        this(null, new SafeDiagnosisParser(), new AiUsageLedger());
    }

    private static HttpClient defaultHttpClient() {
        // The controlled Windows/JDK environment fails certificate validation
        // during HTTP/2 negotiation, while the same endpoint is reachable over
        // HTTP/1.1. Pinning the protocol keeps the API boundary deterministic.
        try {
            SSLContext tls12 = SSLContext.getInstance("TLSv1.2");
            tls12.init(null, null, null);
            return HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .sslContext(tls12)
                    .connectTimeout(Duration.ofSeconds(30))
                    .build();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to initialize the approved TLS 1.2 API client", exception);
        }
    }

    private HttpClient resolvedHttpClient() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = defaultHttpClient();
                }
            }
        }
        return httpClient;
    }

    OpenAiResponsesClient(HttpClient httpClient, SafeDiagnosisParser parser) {
        this(httpClient, parser, new AiUsageLedger());
    }

    OpenAiResponsesClient(HttpClient httpClient, SafeDiagnosisParser parser, AiUsageLedger usageLedger) {
        this.httpClient = httpClient;
        this.parser = parser;
        this.usageLedger = usageLedger;
    }

    public SafeDiagnosisParser.ParseResult diagnose(AiConfiguration configuration, String requestJson) {
        if (!configuration.enabled()) {
            return SafeDiagnosisParser.ParseResult.abstained("AI client is disabled");
        }
        if (!"openai".equalsIgnoreCase(configuration.provider())) {
            return SafeDiagnosisParser.ParseResult.abstained("Unsupported AI provider");
        }
        Instant startedAt = Instant.now();
        if (configuration.diagnosisDeadlineSeconds() == 0) {
            record(configuration, startedAt, 0, true, 0, 0, 0, "deadline-not-configured");
            return SafeDiagnosisParser.ParseResult.abstained("AI diagnosis deadline is not frozen");
        }
        int attempts = 0;
        long inputTokens = 0;
        long outputTokens = 0;
        long reasoningTokens = 0;
        long deadlineNanos = System.nanoTime()
                + Duration.ofSeconds(configuration.diagnosisDeadlineSeconds()).toNanos();
        try {
            while (attempts <= configuration.maxTechnicalRetries()) {
                attempts++;
                long remainingNanos = deadlineNanos - System.nanoTime();
                if (remainingNanos <= 0) {
                    record(configuration, startedAt, attempts - 1, true, inputTokens, outputTokens,
                            reasoningTokens, "diagnosis-deadline");
                    return SafeDiagnosisParser.ParseResult.abstained("AI diagnosis deadline reached");
                }
                long remainingMillis = Math.max(1, Duration.ofNanos(remainingNanos).toMillis());
                HttpRequest request = HttpRequest.newBuilder(RESPONSES_URI)
                        .timeout(Duration.ofMillis(Math.min(configuration.requestTimeoutSeconds() * 1000L, remainingMillis)))
                        .header("Authorization", "Bearer " + configuration.apiKey())
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                        .build();
                HttpResponse<String> response = resolvedHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
                if ((response.statusCode() == 429 || response.statusCode() >= 500)
                        && attempts <= configuration.maxTechnicalRetries()) {
                    continue;
                }
                if (response.statusCode() < 200 || response.statusCode() >= 300
                        || response.body().length() > configuration.maxResponseBytes()) {
                    record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens,
                            "http-status-" + response.statusCode() + errorCodeSuffix(response.body()));
                    return SafeDiagnosisParser.ParseResult.abstained("AI response was unavailable or exceeded the limit");
                }
                Usage usage = usage(response.body());
                inputTokens = usage.inputTokens();
                outputTokens = usage.outputTokens();
                reasoningTokens = usage.reasoningTokens();
                SafeDiagnosisParser.ParseResult result = parser.parse(extractModelJson(response.body()));
                record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens,
                        result.abstained() ? "abstained" : "diagnosed");
                return result;
            }
            record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens, "retry-limit");
            return SafeDiagnosisParser.ParseResult.abstained("Technical retry limit reached");
        } catch (HttpTimeoutException exception) {
            record(configuration, startedAt, attempts, true, inputTokens, outputTokens, reasoningTokens,
                    "diagnosis-deadline");
            return SafeDiagnosisParser.ParseResult.abstained("AI diagnosis deadline reached");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens, "interrupted");
            return SafeDiagnosisParser.ParseResult.abstained("AI request was interrupted");
        } catch (SSLHandshakeException exception) {
            // The managed JDK can fail during the HttpClient TLS handshake even
            // though the same local endpoint is reachable through the JDK's
            // URLConnection stack. Retry once through that bounded transport;
            // no credentials or request content are written to evidence.
            return diagnoseWithUrlConnection(configuration, requestJson, startedAt, attempts);
        } catch (IOException | RuntimeException exception) {
            // Persist only the exception class; request content and credentials
            // are never written to the usage ledger.
            record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens,
                    "request-failed-" + exception.getClass().getSimpleName());
            return SafeDiagnosisParser.ParseResult.abstained("AI request failed or timed out");
        }
    }

    private SafeDiagnosisParser.ParseResult diagnoseWithUrlConnection(AiConfiguration configuration,
                                                                       String requestJson,
                                                                       Instant startedAt,
                                                                       int attempts) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(RESPONSES_URI.toString()).openConnection();
            connection.setConnectTimeout(configuration.requestTimeoutSeconds() * 1000);
            connection.setReadTimeout(configuration.requestTimeoutSeconds() * 1000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + configuration.apiKey());
            connection.setRequestProperty("Content-Type", "application/json");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(requestJson.getBytes(StandardCharsets.UTF_8));
            }
            int status = connection.getResponseCode();
            try (InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                String body = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                if (status < 200 || status >= 300 || body.length() > configuration.maxResponseBytes()) {
                    record(configuration, startedAt, attempts + 1, false, 0, 0, 0,
                            "fallback-http-status-" + status + errorCodeSuffix(body));
                    return SafeDiagnosisParser.ParseResult.abstained("AI response was unavailable or exceeded the limit");
                }
                SafeDiagnosisParser.ParseResult result = parser.parse(extractModelJson(body));
                record(configuration, startedAt, attempts + 1, false, usage(body).inputTokens(),
                        usage(body).outputTokens(), usage(body).reasoningTokens(),
                        result.abstained() ? "fallback-abstained" : "fallback-diagnosed");
                return result;
            }
        } catch (IOException | RuntimeException fallbackFailure) {
            record(configuration, startedAt, attempts + 1, false, 0, 0, 0,
                    "fallback-failed-" + fallbackFailure.getClass().getSimpleName());
            return SafeDiagnosisParser.ParseResult.abstained("AI request failed or timed out");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static final java.util.regex.Pattern ERROR_CODE =
            java.util.regex.Pattern.compile("\"code\"\\s*:\\s*\"([a-z0-9_]{1,40})\"");

    /**
     * A 429 is either a transient rate limit or exhausted quota, and only the provider's error
     * code tells them apart. Only that short lowercase code is kept: never the body or any
     * request content, so the ledger cannot leak credentials or evidence.
     */
    static String errorCodeSuffix(String responseBody) {
        if (responseBody == null) return "";
        java.util.regex.Matcher matcher = ERROR_CODE.matcher(responseBody);
        return matcher.find() ? ":" + matcher.group(1) : "";
    }

    private void record(AiConfiguration configuration, Instant startedAt, int attempts, boolean deadlineExceeded,
                        long inputTokens, long outputTokens, long reasoningTokens, String outcome) {
        Instant completedAt = Instant.now();
        usageLedger.append(configuration.usageLogPath(), new AiUsageRecord(
                startedAt, completedAt, Duration.between(startedAt, completedAt).toMillis(), attempts,
                deadlineExceeded, inputTokens, outputTokens, reasoningTokens, null, outcome));
    }

    private Usage usage(String responseBody) throws IOException {
        JsonNode usage = mapper.readTree(responseBody).path("usage");
        return new Usage(usage.path("input_tokens").asLong(0), usage.path("output_tokens").asLong(0),
                usage.path("output_tokens_details").path("reasoning_tokens").asLong(0));
    }

    private record Usage(long inputTokens, long outputTokens, long reasoningTokens) {
    }

    /** Responses API wraps the model JSON inside output[].content[].text. */
    private String extractModelJson(String responseBody) throws IOException {
        JsonNode root = mapper.readTree(responseBody);
        if (!root.has("output")) {
            return responseBody;
        }
        for (JsonNode output : root.path("output")) {
            for (JsonNode content : output.path("content")) {
                if ("output_text".equals(content.path("type").asText())
                        && content.path("text").isTextual()) {
                    return content.path("text").asText();
                }
            }
        }
        return "";
    }
}
