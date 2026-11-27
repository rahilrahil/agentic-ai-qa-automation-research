package com.raheel.agenticqa.safety;

import java.util.Map;
import java.util.Objects;

/** Immutable, auditable risk result. Missing factor evidence cannot permit recovery. */
public record RiskAssessment(Map<RiskFactor, Integer> scores, int total, RiskBand band,
                             boolean evidenceComplete, String explanation) {
    public RiskAssessment {
        scores = Map.copyOf(Objects.requireNonNull(scores, "scores is required"));
        Objects.requireNonNull(band, "band is required");
        if (total < 0 || total > 8) throw new IllegalArgumentException("total must be 0..8");
        if (explanation == null || explanation.isBlank()) throw new IllegalArgumentException("explanation is required");
    }

    public enum RiskBand { LOW, MEDIUM, HIGH, UNKNOWN }
}
