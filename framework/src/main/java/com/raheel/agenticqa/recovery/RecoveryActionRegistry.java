package com.raheel.agenticqa.recovery;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/** Resolves only explicitly registered application/scenario recovery callbacks. */
public final class RecoveryActionRegistry {
    private final Map<String, BoundedRecoveryExecutor.RecoveryAction> actions;

    public RecoveryActionRegistry(Map<String, BoundedRecoveryExecutor.RecoveryAction> actions) {
        Objects.requireNonNull(actions, "actions is required");
        if (actions.keySet().stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new IllegalArgumentException("Recovery scenario IDs must not be blank");
        }
        this.actions = Map.copyOf(actions);
    }

    public BoundedRecoveryExecutor.RecoveryAction actionFor(String scenarioId) {
        if (scenarioId == null || scenarioId.isBlank()) {
            throw new IllegalArgumentException("scenarioId is required");
        }
        var action = actions.get(scenarioId);
        if (action == null) throw new IllegalStateException("No recovery callback registered for " + scenarioId);
        return action;
    }

    public BoundedRecoveryExecutor.RecoveryResult execute(String scenarioId, RecoveryRequest request,
                                                           com.raheel.agenticqa.safety.SafetyDecision decision,
                                                           com.raheel.agenticqa.safety.RiskAssessment risk) {
        return new BoundedRecoveryExecutor().execute(request, decision, risk, actionFor(scenarioId));
    }

    public BoundedRecoveryExecutor.RecoveryResult execute(String scenarioId, RecoveryRequest request,
                                                           com.raheel.agenticqa.safety.SafetyDecision decision,
                                                           com.raheel.agenticqa.safety.RiskAssessment risk,
                                                           boolean riskGateActive) {
        return new BoundedRecoveryExecutor().execute(request, decision, risk, actionFor(scenarioId), riskGateActive);
    }
}
