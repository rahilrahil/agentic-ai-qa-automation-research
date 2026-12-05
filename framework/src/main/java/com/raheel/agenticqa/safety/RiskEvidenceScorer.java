package com.raheel.agenticqa.safety;

import java.util.EnumMap;
import java.util.Map;

/** Applies the proposal's fixed 0–2 mapping to explicit permitted-evidence facts. */
public final class RiskEvidenceScorer {
    public Map<RiskFactor, RiskEvidenceEmitter.FactorEvidence> score(RiskEvidenceFacts facts,
                                                                       Map<RiskFactor, String> sources) {
        if (facts == null || sources == null) throw new IllegalArgumentException("facts and sources are required");
        EnumMap<RiskFactor, RiskEvidenceEmitter.FactorEvidence> result = new EnumMap<>(RiskFactor.class);
        result.put(RiskFactor.TARGET_AMBIGUITY, evidence(facts.targetAmbiguity().ordinal(),
                sources.get(RiskFactor.TARGET_AMBIGUITY), facts.targetAmbiguity().name()));
        result.put(RiskFactor.EVIDENCE_CONFLICT, evidence(facts.evidenceConflict().ordinal(),
                sources.get(RiskFactor.EVIDENCE_CONFLICT), facts.evidenceConflict().name()));
        result.put(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, evidence(facts.actionImpact().ordinal(),
                sources.get(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY), facts.actionImpact().name()));
        result.put(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, evidence(facts.sideEffectSignal().ordinal(),
                sources.get(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL), facts.sideEffectSignal().name()));
        return result;
    }

    private RiskEvidenceEmitter.FactorEvidence evidence(int score, String source, String fact) {
        if (source == null || source.isBlank()) throw new IllegalArgumentException("Source is required for " + fact);
        return new RiskEvidenceEmitter.FactorEvidence(score, source, "Permitted evidence fact: " + fact);
    }
}
