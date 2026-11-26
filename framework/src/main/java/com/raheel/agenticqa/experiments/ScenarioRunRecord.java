package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ExecutionStatus;

import java.time.Instant;
import java.util.Objects;

/** One immutable scenario repeat; its identity includes the scenario and repeat number. */
public record ScenarioRunRecord(String scenarioId, int repeatNumber, ExecutionStatus status,
                               String incompleteReason, Instant startedAt) {
    public ScenarioRunRecord {
        if (scenarioId == null || scenarioId.isBlank()) {
            throw new IllegalArgumentException("scenarioId is required");
        }
        if (repeatNumber < 1 || repeatNumber > 5) {
            throw new IllegalArgumentException("repeatNumber must be between 1 and 5");
        }
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(startedAt, "startedAt is required");
        if (status == ExecutionStatus.INCOMPLETE && (incompleteReason == null || incompleteReason.isBlank())) {
            throw new IllegalArgumentException("incompleteReason is required for an incomplete run");
        }
    }
}
