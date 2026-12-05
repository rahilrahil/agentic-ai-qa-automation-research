package com.raheel.agenticqa.evidence;

import com.raheel.agenticqa.config.FrameworkConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Records HTTP/service-health status from the configured application health URL. */
public final class ServiceHealthEvidence {
    // Lazy: HttpClient initialization opens a loopback selector thread on some JVMs.
    // Deferring it to the first actual health check avoids failures during injection.
    private volatile HttpClient client;

    private HttpClient resolvedClient() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
                }
            }
        }
        return client;
    }

    public void record(ScenarioEvidenceRecorder recorder, FrameworkConfig.ApplicationConfig application,
                       int timeoutSeconds) {
        String healthUrl = application.healthUrl();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(healthUrl))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .GET().build();
            HttpResponse<Void> response = resolvedClient().send(request, HttpResponse.BodyHandlers.discarding());
            recorder.record("SERVICE_HEALTH", "Configured health URL checked", Map.of(
                    "application", application.displayName(), "url", healthUrl,
                    "httpStatus", String.valueOf(response.statusCode())));
        } catch (Exception exception) {
            recorder.record("SERVICE_HEALTH", "Configured health URL unavailable", Map.of(
                    "application", application.displayName(), "url", healthUrl,
                    "error", exception.getClass().getSimpleName() + ": " + exception.getMessage()));
        }
    }
}
