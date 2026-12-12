package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP access used by independent oracles and health probes. It bypasses the browser and any fault
 * proxy so the oracle observes the application's own state through a separate channel.
 */
public final class IndependentChannel {
    private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public record Response(int status, String body) {
        public boolean ok() {
            return status >= 200 && status < 400;
        }
    }

    /** @return the response, or status -1 with an empty body when the service is unreachable */
    public Response get(String url, String bearerToken) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET();
            if (bearerToken != null && !bearerToken.isBlank()) request.header("Authorization", "Bearer " + bearerToken);
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        } catch (IOException exception) {
            return new Response(-1, "");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new Response(-1, "");
        }
    }

    public Response get(String url) {
        return get(url, null);
    }

    public Response postJson(String url, String json) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        } catch (IOException exception) {
            return new Response(-1, "");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new Response(-1, "");
        }
    }

    public JsonNode json(String body) {
        try {
            return mapper.readTree(body);
        } catch (IOException exception) {
            return mapper.missingNode();
        }
    }
}
