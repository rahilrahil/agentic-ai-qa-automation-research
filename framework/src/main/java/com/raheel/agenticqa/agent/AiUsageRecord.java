package com.raheel.agenticqa.agent;

import java.math.BigDecimal;
import java.time.Instant;

/** One redacted, per-call usage record; it never contains an API key or prompt contents. */
public record AiUsageRecord(
        Instant startedAt,
        Instant completedAt,
        long latencyMillis,
        int attempts,
        boolean deadlineExceeded,
        long inputTokens,
        long outputTokens,
        long reasoningTokens,
        BigDecimal estimatedCostUsd,
        String outcome) {
}
