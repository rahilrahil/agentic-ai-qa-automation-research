package com.raheel.agenticqa.confirmatory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Decides when the whole study must stop. The pilot kept running through an AI-provider outage and
 * recorded 167 undiagnosed runs as passing; this rule makes persistent infrastructure failure end the
 * run instead. Pure logic so it can be unit-tested without a browser or an API.
 *
 * <p>Halt conditions: a fatal provider failure (exhausted credit, invalid key); two consecutive
 * provider failures; the same harness error cause three times; or the token budget being exceeded.
 */
public final class HaltRule {
    private final long maxTotalInputTokens;
    private long inputTokens;
    private int consecutiveProviderFailures;
    private final Map<String, Integer> causeCounts = new HashMap<>();

    public HaltRule(long maxTotalInputTokens) {
        this.maxTotalInputTokens = maxTotalInputTokens;
    }

    /** @return the reason to halt after observing this run, or empty to continue */
    public Optional<String> observe(RunMeasurement run) {
        if (run.diagnosis != null) inputTokens += run.diagnosis.inputTokens();
        if (run.errorCause == null) {
            consecutiveProviderFailures = 0;
        } else {
            if (run.errorCause.startsWith("provider-")) consecutiveProviderFailures++;
            else consecutiveProviderFailures = 0;
            if (run.errorFatal) return Optional.of("fatal provider failure: " + run.errorCause);
            int seen = causeCounts.merge(run.errorCause, 1, Integer::sum);
            if (seen >= 3) return Optional.of("same error cause three times: " + run.errorCause);
            if (consecutiveProviderFailures >= 2) return Optional.of("two consecutive provider failures");
        }
        if (inputTokens > maxTotalInputTokens) {
            return Optional.of("input-token budget exceeded: " + inputTokens + " > " + maxTotalInputTokens);
        }
        return Optional.empty();
    }

    public long inputTokens() {
        return inputTokens;
    }
}
