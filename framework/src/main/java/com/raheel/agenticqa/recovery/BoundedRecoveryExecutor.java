package com.raheel.agenticqa.recovery;

import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.SafetyDecision;

import java.time.Duration;
import java.util.Objects;

/** Executes at most one approved locator or timing recovery and never edits source/test data. */
public final class BoundedRecoveryExecutor {
    public static final Duration MAX_TIMING_WAIT = Duration.ofSeconds(10);
    private boolean used;

    public RecoveryResult execute(RecoveryRequest request, SafetyDecision decision,
                                  RiskAssessment risk, RecoveryAction action) {
        return execute(request, decision, risk, action, true);
    }

    /** Executes with the comparison arm's explicit risk-gate placement. */
    public RecoveryResult execute(RecoveryRequest request, SafetyDecision decision,
                                  RiskAssessment risk, RecoveryAction action,
                                  boolean riskGateActive) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(decision, "decision is required");
        Objects.requireNonNull(risk, "risk is required");
        Objects.requireNonNull(action, "action is required");
        if (used) return RecoveryResult.abstained("recovery-already-used");
        if (!decision.recoveryPermitted()
                || (riskGateActive && (!risk.evidenceComplete()
                || risk.band() != RiskAssessment.RiskBand.LOW))) {
            return RecoveryResult.abstained("safety-gate-denied");
        }
        RecoveryType type;
        try {
            type = RecoveryType.valueOf(request.type().trim().toUpperCase());
        } catch (Exception exception) {
            return RecoveryResult.abstained("unsupported-recovery-type");
        }
        if (type == RecoveryType.TIMING && request.waitDuration().compareTo(MAX_TIMING_WAIT) > 0) {
            return RecoveryResult.abstained("timing-limit-exceeded");
        }
        if (type != RecoveryType.LOCATOR && type != RecoveryType.TIMING) {
            return RecoveryResult.abstained("unsupported-recovery-type");
        }
        used = true;
        action.apply(type, request.target(), request.waitDuration());
        return new RecoveryResult(true, "recovery-executed", "One bounded recovery action executed");
    }

    @FunctionalInterface
    public interface RecoveryAction {
        void apply(RecoveryType type, String target, Duration wait);
    }

    public enum RecoveryType { LOCATOR, TIMING }

    public record RecoveryResult(boolean executed, String reasonCode, String explanation) {
        static RecoveryResult abstained(String reason) {
            return new RecoveryResult(false, reason, "Recovery was not executed");
        }
    }
}
