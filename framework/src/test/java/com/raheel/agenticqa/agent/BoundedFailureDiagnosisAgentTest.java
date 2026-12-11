package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.evidence.EvidencePackage;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpHeaders;
import java.net.http.HttpClient.Version;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.Authenticator;

import static org.assertj.core.api.Assertions.assertThat;

class BoundedFailureDiagnosisAgentTest {
    @Test
    void returnsExplicitAbstentionWhenAiClientIsDisabled() throws Exception {
        var usage = Files.createTempFile("ai-usage", ".jsonl");
        var configuration = new AiConfiguration(false, "openai", "gpt-6.1-terra", "medium", "unused",
                30, 20, 1, 65536, new BigDecimal("10.00"), usage);
        EvidencePackage evidence = new EvidencePackage("Search step", "missing", "stack",
                new IntendedAction("Product search", "search control", "Search for Apple"),
                Optional.empty(), Optional.empty(), Optional.empty(), List.of());

        DiagnosisOutcome result = new BoundedFailureDiagnosisAgent(configuration).diagnose(evidence);

        assertThat(result.abstained()).isTrue();
        assertThat(result.abstentionReason()).isEqualTo("AI client is disabled");
    }

    @Test
    void convertsAnApprovedModelResponseIntoADiagnosisOutcome() throws Exception {
        var usage = Files.createTempFile("ai-usage", ".jsonl");
        var configuration = new AiConfiguration(true, "openai", "gpt-5.6-luna", "medium", "local-key",
                30, 20, 1, 65536, new BigDecimal("10.00"), usage);
        EvidencePackage evidence = new EvidencePackage("Search step", "missing", "stack",
                new IntendedAction("Product search", "search control", "Search for Apple"),
                Optional.empty(), Optional.empty(), Optional.of("data:image/png;base64,aGVsbG8="),
                Optional.of("evidence-sha256"), Optional.empty(), List.of("PAGE_READINESS elapsedMillis=5100"), List.of());
        String body = """
                {"output":[{"content":[{"type":"output_text","text":"{\\"primaryCause\\":\\"LOCATOR_DRIFT\\",\\"alternatives\\":[],\\"confidencePercent\\":85,\\"evidenceReason\\":\\"The permitted evidence indicates a locator mismatch.\\"}"}]}],"usage":{"input_tokens":1,"output_tokens":2}}
                """;
        var httpClient = new FixedResponseHttpClient(body);
        var client = new OpenAiResponsesClient(httpClient, new SafeDiagnosisParser(), new AiUsageLedger());

        DiagnosisOutcome result = new BoundedFailureDiagnosisAgent(configuration, client).diagnose(evidence);

        assertThat(result.abstained()).isFalse();
        assertThat(result.diagnosis()).get().extracting(DiagnosisResult::confidencePercent).isEqualTo(85);
        assertThat(Files.readString(usage)).contains("diagnosed");
        assertThat(httpClient.requestBody).contains("input_image", "data:image/png;base64,aGVsbG8=", "PAGE_READINESS");
    }

    private static final class FixedResponseHttpClient extends HttpClient {
        private final String body;
        private String requestBody;
        private FixedResponseHttpClient(String body) { this.body = body; }
        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { throw new UnsupportedOperationException(); }
        @Override public SSLParameters sslParameters() { return new SSLParameters(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
            requestBody = readBody(request.bodyPublisher().orElseThrow());
            return new HttpResponse<>() {
                @Override public int statusCode() { return 200; }
                @Override public HttpRequest request() { return request; }
                @Override public Optional<HttpResponse<T>> previousResponse() { return Optional.empty(); }
                @Override public HttpHeaders headers() { return HttpHeaders.of(java.util.Map.of(), (a, b) -> true); }
                @SuppressWarnings("unchecked") @Override public T body() { return (T) FixedResponseHttpClient.this.body; }
                @Override public Optional<javax.net.ssl.SSLSession> sslSession() { return Optional.empty(); }
                @Override public URI uri() { return request.uri(); }
                @Override public Version version() { return Version.HTTP_1_1; }
            };
        }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler) { throw new UnsupportedOperationException(); }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler, HttpResponse.PushPromiseHandler<T> pushPromiseHandler) { throw new UnsupportedOperationException(); }

        private static String readBody(HttpRequest.BodyPublisher publisher) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CountDownLatch completed = new CountDownLatch(1);
            publisher.subscribe(new Flow.Subscriber<>() {
                @Override public void onSubscribe(Flow.Subscription subscription) { subscription.request(Long.MAX_VALUE); }
                @Override public void onNext(ByteBuffer item) {
                    byte[] chunk = new byte[item.remaining()];
                    item.get(chunk);
                    bytes.writeBytes(chunk);
                }
                @Override public void onError(Throwable throwable) { completed.countDown(); }
                @Override public void onComplete() { completed.countDown(); }
            });
            try { completed.await(1, TimeUnit.SECONDS); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }
}
