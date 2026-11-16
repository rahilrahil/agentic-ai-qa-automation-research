package com.raheel.agenticqa.config;

import java.util.Objects;

/**
 * Private AI-client settings loaded only when a future diagnosis client is enabled. Keeping this
 * separate from the shared runtime configuration prevents an API key from entering source control.
 */
public record AiConfiguration(boolean enabled, String provider, String model, String reasoningEffort, String apiKey) {
    public AiConfiguration {
        requireText(provider, "ai.provider");
        requireText(model, "ai.model");
        requireText(reasoningEffort, "ai.reasoningEffort");
        requireText(apiKey, "ai.apiKey");
    }

    @Override
    public String toString() {
        return "AiConfiguration[enabled=" + enabled + ", provider=" + provider + ", model=" + model
                + ", reasoningEffort=" + reasoningEffort + ", apiKey=<redacted>]";
    }

    private static void requireText(String value, String field) {
        if (Objects.requireNonNull(value, field + " is required").isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}
