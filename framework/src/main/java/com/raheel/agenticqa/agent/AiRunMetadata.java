package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;

/** Non-secret model settings recorded alongside each future diagnosis result. */
public record AiRunMetadata(String provider, String model, String reasoningEffort, String promptVersion) {
    public static AiRunMetadata from(AiConfiguration configuration) {
        return new AiRunMetadata(configuration.provider(), configuration.model(),
                configuration.reasoningEffort(), DiagnosisPrompt.VERSION);
    }
}
