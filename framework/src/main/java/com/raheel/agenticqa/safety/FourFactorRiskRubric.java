package com.raheel.agenticqa.safety;

import java.util.EnumMap;
import java.util.Map;

/** Deterministically applies the approved 0–2 four-factor risk rubric. */
public final class FourFactorRiskRubric {
    public RiskAssessment assess(Map<RiskFactor, Integer> suppliedScores,
                                  Map<RiskFactor, String> supportingEvidence) {
        if (suppliedScores == null || supportingEvidence == null) {
            throw new IllegalArgumentException("Risk scores and supporting evidence are required");
        }
        EnumMap<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) {
            Integer score = suppliedScores.get(factor);
            String evidence = supportingEvidence.get(factor);
            if (score == null || score < 0 || score > 2 || evidence == null || evidence.isBlank()) {
                return new RiskAssessment(Map.of(), 0, RiskAssessment.RiskBand.UNKNOWN, false,
                        "Missing or invalid evidence for " + factor);
            }
            scores.put(factor, score);
        }
        int total = scores.values().stream().mapToInt(Integer::intValue).sum();
        RiskAssessment.RiskBand band = total <= 2 ? RiskAssessment.RiskBand.LOW
                : total <= 5 ? RiskAssessment.RiskBand.MEDIUM : RiskAssessment.RiskBand.HIGH;
        return new RiskAssessment(scores, total, band, true,
                "Four-factor score calculated from supporting evidence");
    }
}
