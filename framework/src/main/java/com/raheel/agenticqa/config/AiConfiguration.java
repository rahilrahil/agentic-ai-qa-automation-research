package com.raheel.agenticqa.config;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Private AI-client settings loaded only when a future diagnosis client is enabled. Keeping this
 * separate from the shared runtime configuration prevents an API key from entering source control.
 */
public record AiConfiguration(
        boolean enabled,
        String provider,
        String model,
        String reasoningEffort,
        String apiKey,
        int requestTimeoutSeconds,
        int diagnosisDeadlineSeconds,
        int maxTechnicalRetries,
        int maxResponseBytes,
        BigDecimal fundingLimitUsd,
        Path usageLogPath) {
    public AiConfiguration {
        requireText(provider, "ai.provider");
        requireText(model, "ai.model");
        requireText(reasoningEffort, "ai.reasoningEffort");
        requireText(apiKey, "ai.apiKey");
        requireNonNegative(requestTimeoutSeconds, "ai.requestTimeoutSeconds");
        requireNonNegative(diagnosisDeadlineSeconds, "ai.diagnosisDeadlineSeconds");
        requireNonNegative(maxTechnicalRetries, "ai.maxTechnicalRetries");
        if (maxResponseBytes <= 0) {
            throw new IllegalArgumentException("ai.maxResponseBytes must be positive");
        }
        if (fundingLimitUsd == null || fundingLimitUsd.signum() < 0) {
            throw new IllegalArgumentException("ai.fundingLimitUsd must be non-negative");
        }
        Objects.requireNonNull(usageLogPath, "ai.usageLogPath is required");
    }

    @Override
    public String toString() {
        return "AiConfiguration[enabled=" + enabled + ", provider=" + provider + ", model=" + model
                + ", reasoningEffort=" + reasoningEffort + ", requestTimeoutSeconds=" + requestTimeoutSeconds
                + ", diagnosisDeadlineSeconds=" + diagnosisDeadlineSeconds + ", maxTechnicalRetries="
                + maxTechnicalRetries + ", maxResponseBytes=" + maxResponseBytes + ", fundingLimitUsd="
                + fundingLimitUsd + ", usageLogPath=" + usageLogPath + ", apiKey=<redacted>]";
    }

    private static void requireText(String value, String field) {
        if (Objects.requireNonNull(value, field + " is required").isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private static void requireNonNegative(int value, String field) {
        if (value < 0) {
            throw new IllegalArgumentException(field + " must be zero or positive");
        }
    }
}
