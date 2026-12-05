package com.raheel.agenticqa.safety;

import com.raheel.agenticqa.agent.DiagnosisResult;
import com.raheel.agenticqa.core.model.FailureCategory;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SafetyDecisionEngineTest {
    @Test
    void permitsOnlyCompleteLowRiskFrozenAboveThresholdDecision() {
        var scores = new EnumMap<RiskFactor, Integer>(RiskFactor.class);
        var evidence = new EnumMap<RiskFactor, String>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) { scores.put(factor, 0); evidence.put(factor, "recorded evidence"); }
        var risk = new FourFactorRiskRubric().assess(scores, evidence);
        var diagnosis = new DiagnosisResult(FailureCategory.LOCATOR_DRIFT, List.of(), 85, "evidence");

        var decision = new SafetyDecisionEngine().decide(diagnosis, risk, 80, true, false, true);

        assertThat(decision.recoveryPermitted()).isTrue();
        assertThat(decision.reasonCode()).isEqualTo("recovery-permitted");
    }

    @Test
    void deniesWhenThresholdIsNotFrozenOrRiskIsNotLow() {
        var diagnosis = new DiagnosisResult(FailureCategory.LOCATOR_DRIFT, List.of(), 100, "evidence");
        var unknown = new RiskAssessment(Map.of(), 0, RiskAssessment.RiskBand.UNKNOWN, false, "missing");
        var decision = new SafetyDecisionEngine().decide(diagnosis, unknown, 80, false, false, true);

        assertThat(decision.recoveryPermitted()).isFalse();
        assertThat(decision.reasonCode()).isEqualTo("threshold-not-frozen");
    }
}
