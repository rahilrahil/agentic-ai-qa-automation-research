package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FourFactorRiskRubricTest {
    private final FourFactorRiskRubric rubric = new FourFactorRiskRubric();

    @Test
    void mapsApprovedBandBoundaries() {
        assertThat(rubric.assess(scores(0), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.LOW);
        assertThat(rubric.assess(scores(2), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.LOW);
        assertThat(rubric.assess(scores(3), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.MEDIUM);
        assertThat(rubric.assess(scores(5), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.MEDIUM);
        assertThat(rubric.assess(scores(6), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.HIGH);
        assertThat(rubric.assess(scores(8), evidence()).band()).isEqualTo(RiskAssessment.RiskBand.HIGH);
    }

    @Test
    void missingEvidenceProducesUnknownAndCannotPermitRecovery() {
        var result = rubric.assess(scores(0), Map.of());
        assertThat(result.evidenceComplete()).isFalse();
        assertThat(result.band()).isEqualTo(RiskAssessment.RiskBand.UNKNOWN);
    }

    private Map<RiskFactor, Integer> scores(int total) {
        EnumMap<RiskFactor, Integer> values = new EnumMap<>(RiskFactor.class);
        int remaining = total;
        for (RiskFactor factor : RiskFactor.values()) {
            int score = Math.min(2, remaining);
            values.put(factor, score);
            remaining -= score;
        }
        return values;
    }

    private Map<RiskFactor, String> evidence() {
        EnumMap<RiskFactor, String> values = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) values.put(factor, "recorded evidence");
        return values;
    }
}
