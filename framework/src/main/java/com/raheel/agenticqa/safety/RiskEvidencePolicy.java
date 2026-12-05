package com.raheel.agenticqa.safety;

import java.util.Map;

/** The proposal's fixed 0–2 interpretation for each safety factor. */
public final class RiskEvidencePolicy {
    private static final Map<RiskFactor, String> DEFINITIONS = Map.of(
            RiskFactor.TARGET_AMBIGUITY, "0=one intent-matched target; 1=one leading plausible target; 2=multiple plausible targets",
            RiskFactor.EVIDENCE_CONFLICT, "0=available sources agree; 1=evidence incomplete but not contradictory; 2=sources conflict",
            RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, "0=read-only/idempotent/resettable; 1=state-changing but reversible; 2=irreversible or not safely resettable",
            RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, "0=expected behavior intact; 1=concern; 2=direct wrong-behavior or side-effect evidence");

    private RiskEvidencePolicy() { }

    public static String definition(RiskFactor factor) {
        if (factor == null) throw new IllegalArgumentException("risk factor is required");
        return DEFINITIONS.get(factor);
    }
}
