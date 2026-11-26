package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Minimal Responses API boundary with bounded timeout/body and safe parse-or-abstain behavior. */
public final class OpenAiResponsesClient {
    private static final URI RESPONSES_URI = URI.create("https://api.openai.com/v1/responses");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;

    private final HttpClient httpClient;
    private final SafeDiagnosisParser parser;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAiResponsesClient() {
        this(HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build(), new SafeDiagnosisParser());
    }

    OpenAiResponsesClient(HttpClient httpClient, SafeDiagnosisParser parser) {
        this.httpClient = httpClient;
        this.parser = parser;
    }

    public SafeDiagnosisParser.ParseResult diagnose(AiConfiguration configuration, String requestJson) {
        if (!configuration.enabled()) {
            return SafeDiagnosisParser.ParseResult.abstained("AI client is disabled");
        }
        if (!"openai".equalsIgnoreCase(configuration.provider())) {
            return SafeDiagnosisParser.ParseResult.abstained("Unsupported AI provider");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(RESPONSES_URI)
                    .timeout(REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + configuration.apiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300
                    || response.body().length() > MAX_RESPONSE_BYTES) {
                return SafeDiagnosisParser.ParseResult.abstained("AI response was unavailable or exceeded the limit");
            }
            return parser.parse(extractModelJson(response.body()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return SafeDiagnosisParser.ParseResult.abstained("AI request was interrupted");
        } catch (IOException | RuntimeException exception) {
            return SafeDiagnosisParser.ParseResult.abstained("AI request failed or timed out");
        }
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
