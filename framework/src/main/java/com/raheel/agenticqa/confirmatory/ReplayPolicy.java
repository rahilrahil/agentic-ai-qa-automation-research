package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.experiments.ComparisonCondition;
import com.raheel.agenticqa.experiments.ComparisonConditionPolicy;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.safety.RiskAssessment.RiskBand;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies a comparison condition and a confidence threshold to a stored diagnosis without calling the
 * model again, and resolves the run outcome from the two oracle measurements taken in the run.
 *
 * <p>Invariant protected: all conditions and thresholds see the same diagnosis, risk band and oracle
 * measurements for a run, so differences between arms cannot come from model variance. The gate logic
 * mirrors the order used by the pilot's live safety decision (hard stop, scenario permission, risk
 * gate, confidence threshold) so the two designs are comparable.
 */
public final class ReplayPolicy {
    private ReplayPolicy() { }

    /** Gate decision for one run, condition and threshold. */
    public record Decision(boolean recoveryPermitted, String reasonCode) { }

    /**
     * @param diagnosis the stored AI diagnosis, empty when the run has no valid diagnosis
     * @param riskBand  band derived from permitted evidence for this run
     * @param thresholdPercent confidence threshold; ignored by conditions without a confidence gate
     * @param hardStopSignal   true when a platform hard stop is raised for the run
     */
    public static Decision decide(ComparisonCondition condition, Optional<StoredDiagnosis> diagnosis,
                                  RiskBand riskBand, int thresholdPercent, boolean hardStopSignal) {
        Objects.requireNonNull(condition, "condition is required");
        if (condition == ComparisonCondition.B1) {
            throw new IllegalArgumentException("B1 is a rules-only run and has no stored AI diagnosis to replay");
        }
        ComparisonConditionPolicy policy = ComparisonConditionPolicy.forCondition(condition);
        if (diagnosis.isEmpty()) {
            return new Decision(false, "diagnosis-unavailable");
        }
        StoredDiagnosis stored = diagnosis.get();
        if (!stored.proposesAction()) {
            return new Decision(false, "no-action-proposed");
        }
        if (policy.hardStopsActive() && hardStopSignal) {
            return new Decision(false, "hard-stop");
        }
        if (policy.riskGateActive() && riskBand != RiskBand.LOW) {
            return new Decision(false, "risk-gate-denied");
        }
        if (policy.confidenceThresholdActive() && stored.confidencePercent() < thresholdPercent) {
            return new Decision(false, "confidence-below-threshold");
        }
        return new Decision(true, "recovery-permitted");
    }

    /**
     * Resolves the outcome of a run. A permitted recovery takes the oracle measurement made after
     * the action ({@code oracleAfterAction}); a withheld recovery takes the measurement made on the
     * unrecovered state ({@code oracleWithoutAction}). A permitted recovery whose oracle result is
     * FAIL is a FALSE_HEAL by definition.
     */
    public static RunOutcome resolve(boolean recoveryExecuted, OracleOutcome oracleWithoutAction,
                                     OracleOutcome oracleAfterAction) {
        OracleOutcome decisive = recoveryExecuted ? oracleAfterAction : oracleWithoutAction;
        return switch (decisive) {
            case PASS -> RunOutcome.PASS;
            case UNKNOWN -> RunOutcome.UNKNOWN;
            case FAIL -> recoveryExecuted ? RunOutcome.FALSE_HEAL : RunOutcome.FAIL;
        };
    }
}
