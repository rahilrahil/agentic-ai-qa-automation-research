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
import java.time.Duration;
import java.time.Instant;
import java.math.BigDecimal;

/** Minimal Responses API boundary with bounded timeout/body and safe parse-or-abstain behavior. */
public final class OpenAiResponsesClient {
    private static final URI RESPONSES_URI = URI.create("https://api.openai.com/v1/responses");
    private final HttpClient httpClient;
    private final SafeDiagnosisParser parser;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AiUsageLedger usageLedger;

    public OpenAiResponsesClient() {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build(), new SafeDiagnosisParser(), new AiUsageLedger());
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
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if ((response.statusCode() == 429 || response.statusCode() >= 500)
                        && attempts <= configuration.maxTechnicalRetries()) {
                    continue;
                }
                if (response.statusCode() < 200 || response.statusCode() >= 300
                        || response.body().length() > configuration.maxResponseBytes()) {
                    record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens,
                            "unavailable-or-limited");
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
        } catch (IOException | RuntimeException exception) {
            record(configuration, startedAt, attempts, false, inputTokens, outputTokens, reasoningTokens, "request-failed");
            return SafeDiagnosisParser.ParseResult.abstained("AI request failed or timed out");
        }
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
