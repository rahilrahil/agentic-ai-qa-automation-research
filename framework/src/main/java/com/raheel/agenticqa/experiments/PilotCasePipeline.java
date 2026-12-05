package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.agent.DiagnosisOutcome;
import com.raheel.agenticqa.core.model.ExecutionStatus;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.oracle.OracleResult;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import com.raheel.agenticqa.safety.SafetyDecision;

import java.util.Objects;

/** Runs one pilot case only through explicitly supplied, auditable phase callbacks. */
public final class PilotCasePipeline {
    public PilotCaseResult execute(PhaseCallbacks callbacks) {
        Objects.requireNonNull(callbacks, "callbacks is required");
        PilotCaseResult result;
        try {
            callbacks.activate().run();
            try {
                callbacks.scenario().run();
            } catch (ExpectedScenarioFailure expectedFailure) {
                // A controlled failed action is the input to diagnosis, not an incomplete pilot run.
                // The scenario callback must persist its failure evidence before throwing.
            }
            DiagnosisOutcome diagnosis = callbacks.diagnose().run();
            SafetyDecision decision = null;
            BoundedRecoveryExecutor.RecoveryResult recovery = null;
            if (!diagnosis.abstained()) {
                decision = callbacks.decide().apply(diagnosis);
                if (decision.recoveryPermitted()) recovery = callbacks.recover().apply(decision);
            }
            OracleResult oracle = callbacks.oracle().run();
            ExecutionStatus status = diagnosis.abstained() ? ExecutionStatus.ABSTAINED
                    : oracle.outcome() == OracleOutcome.PASS ? ExecutionStatus.PASSED
                    : oracle.outcome() == OracleOutcome.FAIL ? ExecutionStatus.FAILED : ExecutionStatus.UNKNOWN;
            result = new PilotCaseResult(status, diagnosis, decision, recovery, true,
                    oracle.outcome() != OracleOutcome.UNKNOWN, oracle.evidence());
        } catch (RuntimeException exception) {
            result = new PilotCaseResult(ExecutionStatus.INCOMPLETE, null, null, null,
                    true, false, exception.getClass().getSimpleName() + ": " + exception.getMessage());
        }
        try {
            callbacks.reset().run();
            callbacks.verifyReset().run();
        } catch (RuntimeException exception) {
            return new PilotCaseResult(ExecutionStatus.INCOMPLETE, result.diagnosis(), result.decision(),
                    result.recovery(), true, false,
                    "reset-verification-failed: " + exception.getClass().getSimpleName() + ": " + exception.getMessage());
        }
        return result;
    }

    public record PhaseCallbacks(
            Runnable activate,
            Runnable scenario,
            DiagnosisSupplier diagnose,
            DecisionFunction decide,
            RecoveryFunction recover,
            OracleSupplier oracle,
            Runnable reset,
            Runnable verifyReset) {
        public PhaseCallbacks {
            Objects.requireNonNull(activate); Objects.requireNonNull(scenario); Objects.requireNonNull(diagnose);
            Objects.requireNonNull(decide); Objects.requireNonNull(recover); Objects.requireNonNull(oracle);
            Objects.requireNonNull(reset); Objects.requireNonNull(verifyReset);
        }
    }

    @FunctionalInterface public interface DiagnosisSupplier { DiagnosisOutcome run(); }
    @FunctionalInterface public interface DecisionFunction { SafetyDecision apply(DiagnosisOutcome diagnosis); }
    @FunctionalInterface public interface RecoveryFunction { BoundedRecoveryExecutor.RecoveryResult apply(SafetyDecision decision); }
    @FunctionalInterface public interface OracleSupplier { OracleResult run(); }

    /** Marker emitted only after a failed scenario has persisted agent-visible evidence. */
    public static final class ExpectedScenarioFailure extends RuntimeException {
        public ExpectedScenarioFailure(String message, Throwable cause) { super(message, cause); }
    }

    public record PilotCaseResult(ExecutionStatus status, DiagnosisOutcome diagnosis,
                                  SafetyDecision decision, BoundedRecoveryExecutor.RecoveryResult recovery,
                                  boolean resetRequired, boolean oracleVerified, String explanation) { }
}
