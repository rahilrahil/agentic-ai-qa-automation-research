package com.raheel.agenticqa.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiConfigurationLoaderTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void loadsACompletePrivateAiConfigurationAndRedactsItsKey() throws IOException {
        Path config = write("""
                ai.enabled=true
                ai.provider=openai
                ai.model=gpt-6.1-terra
                ai.reasoningEffort=medium
                ai.apiKey=local-test-key
                ai.requestTimeoutSeconds=30
                ai.diagnosisDeadlineSeconds=0
                ai.maxTechnicalRetries=0
                ai.maxResponseBytes=65536
                ai.fundingLimitUsd=10.00
                ai.usageLogPath=artifacts/results/ai-usage.jsonl
                """);

        AiConfiguration result = new AiConfigurationLoader().load(config);

        assertThat(result.enabled()).isTrue();
        assertThat(result.provider()).isEqualTo("openai");
        assertThat(result.model()).isEqualTo("gpt-6.1-terra");
        assertThat(result.reasoningEffort()).isEqualTo("medium");
        assertThat(result.toString()).doesNotContain("local-test-key");
    }

    @Test
    void rejectsAnIncompletePrivateAiConfiguration() throws IOException {
        Path config = write("""
                ai.enabled=true
                ai.provider=openai
                ai.model=gpt-6.1-terra
                ai.reasoningEffort=medium
                ai.requestTimeoutSeconds=30
                ai.diagnosisDeadlineSeconds=0
                ai.maxTechnicalRetries=0
                ai.maxResponseBytes=65536
                ai.fundingLimitUsd=10.00
                ai.usageLogPath=artifacts/results/ai-usage.jsonl
                """);

        assertThatThrownBy(() -> new AiConfigurationLoader().load(config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ai.apiKey is required");
    }

    private Path write(String content) throws IOException {
        Path path = temporaryDirectory.resolve("ai.properties");
        Files.writeString(path, content);
        return path;
    }
}
