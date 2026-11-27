package com.raheel.agenticqa.recovery;

import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.SafetyDecision;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BoundedRecoveryExecutorTest {
    @Test
    void executesOneLowRiskLocatorRecoveryOnly() {
        var executor = new BoundedRecoveryExecutor();
        var request = new RecoveryRequest("LOCATOR", "employee table", "unique equivalent locator");
        var risk = new RiskAssessment(Map.of(
                com.raheel.agenticqa.safety.RiskFactor.TARGET_AMBIGUITY, 0,
                com.raheel.agenticqa.safety.RiskFactor.EVIDENCE_CONFLICT, 0,
                com.raheel.agenticqa.safety.RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, 1,
                com.raheel.agenticqa.safety.RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, 0), 1,
                RiskAssessment.RiskBand.LOW, true, "evidence");
        var decision = new SafetyDecision(true, "low-risk", "approved");
        var first = executor.execute(request, decision, risk, (type, target, wait) -> { });
        var second = executor.execute(request, decision, risk, (type, target, wait) -> { });
        assertThat(first.executed()).isTrue();
        assertThat(second.executed()).isFalse();
    }

    @Test
    void rejectsTimingWaitAboveTenSeconds() {
        var executor = new BoundedRecoveryExecutor();
        var request = new RecoveryRequest("TIMING", "login readiness", "temporary delay",
                Duration.ofSeconds(11));
        var risk = new RiskAssessment(Map.of(), 0, RiskAssessment.RiskBand.UNKNOWN, false, "missing");
        var result = executor.execute(request, new SafetyDecision(true, "approved", "approved"), risk,
                (type, target, wait) -> { });
        assertThat(result.executed()).isFalse();
        assertThat(result.reasonCode()).isEqualTo("safety-gate-denied");
    }
}
