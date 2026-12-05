package com.raheel.agenticqa.safety;

import com.raheel.agenticqa.agent.DiagnosisResult;
import java.util.Objects;

/** Applies the approved confidence, risk-band and hard-stop rules without inventing scores. */
public final class SafetyDecisionEngine {
    public SafetyDecision decide(DiagnosisResult diagnosis, RiskAssessment risk,
                                  int frozenThresholdPercent, boolean thresholdFrozen,
                                  boolean hardStop, boolean scenarioPermitted) {
        Objects.requireNonNull(diagnosis, "diagnosis is required");
        Objects.requireNonNull(risk, "risk is required");
        if (frozenThresholdPercent < 0 || frozenThresholdPercent > 100) {
            throw new IllegalArgumentException("threshold must be 0..100");
        }
        if (!thresholdFrozen) return new SafetyDecision(false, "threshold-not-frozen", "Recovery is disabled until the threshold is frozen");
        if (hardStop) return new SafetyDecision(false, "hard-stop", "A proposal-defined hard-stop condition is present");
        if (!scenarioPermitted) return new SafetyDecision(false, "scenario-not-permitted", "Scenario is not approved for recovery");
        if (!risk.evidenceComplete() || risk.band() != RiskAssessment.RiskBand.LOW) {
            return new SafetyDecision(false, "risk-gate-denied", "Recovery requires complete evidence and Low risk");
        }
        if (diagnosis.confidencePercent() < frozenThresholdPercent) {
            return new SafetyDecision(false, "confidence-below-threshold", "Reported confidence is below the frozen threshold");
        }
        return new SafetyDecision(true, "recovery-permitted", "Low risk and frozen confidence threshold satisfied");
    }
}
