package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

/**
 * A single GET with a hard response deadline. The independent channel only reports "unreachable"; fault
 * verification must also tell a slow path from a closed one, so it needs to know whether the deadline expired.
 */
final class TimedRequest {
    private static final HttpClient CLIENT = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();

    /** @param status HTTP status, or -1 when no response arrived */
    record Result(int status, String body, boolean timedOut) {
        boolean answeredOk() {
            return status == 200;
        }
    }

    private TimedRequest() { }

    static Result get(String url, Duration deadline) {
        try {
            HttpResponse<String> response = CLIENT.send(
                    HttpRequest.newBuilder(URI.create(url)).timeout(deadline).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Result(response.statusCode(), response.body(), false);
        } catch (HttpTimeoutException expired) {
            return new Result(-1, "", true);
        } catch (IOException closed) {
            return new Result(-1, "", false);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new Result(-1, "", false);
        }
    }
}
