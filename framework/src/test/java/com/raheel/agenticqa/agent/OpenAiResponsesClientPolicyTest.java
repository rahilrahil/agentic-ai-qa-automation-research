package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiResponsesClientPolicyTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void recordsAnExplicitAbstentionWhenDiagnosisDeadlineIsNotFrozen() throws Exception {
        Path usage = temporaryDirectory.resolve("usage.jsonl");
        AiConfiguration configuration = new AiConfiguration(
                true, "openai", "gpt-6.1-terra", "medium", "secret-key",
                30, 0, 0, 65536, new BigDecimal("10.00"), usage);

        SafeDiagnosisParser.ParseResult result = new OpenAiResponsesClient().diagnose(configuration, "{}");

        assertThat(result.abstained()).isTrue();
        String record = Files.readString(usage);
        assertThat(record).contains("deadline-not-configured");
        assertThat(record).doesNotContain("secret-key");
    }

    @Test
    void keepsOnlyTheShortProviderErrorCodeToTellQuotaFromRateLimit() {
        String quota = "{\"error\":{\"message\":\"You exceeded your current quota\",\"type\":\"insufficient_quota\","
                + "\"code\":\"insufficient_quota\"}}";
        String rate = "{\"error\":{\"message\":\"Rate limit reached\",\"code\":\"rate_limit_exceeded\"}}";

        assertThat(OpenAiResponsesClient.errorCodeSuffix(quota)).isEqualTo(":insufficient_quota");
        assertThat(OpenAiResponsesClient.errorCodeSuffix(rate)).isEqualTo(":rate_limit_exceeded");
        assertThat(OpenAiResponsesClient.errorCodeSuffix("not json")).isEmpty();
        assertThat(OpenAiResponsesClient.errorCodeSuffix(null)).isEmpty();
        assertThat(OpenAiResponsesClient.errorCodeSuffix(quota)).doesNotContain("exceeded your");
    }
}
