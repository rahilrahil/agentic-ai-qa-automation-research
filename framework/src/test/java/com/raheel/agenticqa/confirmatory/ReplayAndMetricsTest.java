package com.raheel.agenticqa.confirmatory;

import static org.assertj.core.api.Assertions.assertThat;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.experiments.ComparisonCondition;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.safety.RiskAssessment.RiskBand;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReplayAndMetricsTest {
    private static StoredDiagnosis diagnosis(int confidence, String action) {
        return new StoredDiagnosis(FailureCategory.LOCATOR_DRIFT, List.of(), confidence, action, "r", "{}", "h", "m", 1, 1);
    }

    @Test
    void sameStoredDiagnosisIsGatedDifferentlyOnlyByThreshold() {
        var stored = Optional.of(diagnosis(75, "A1"));
        assertThat(ReplayPolicy.decide(ComparisonCondition.P, stored, RiskBand.LOW, 70, false).recoveryPermitted()).isTrue();
        var withheld = ReplayPolicy.decide(ComparisonCondition.P, stored, RiskBand.LOW, 80, false);
        assertThat(withheld.recoveryPermitted()).isFalse();
        assertThat(withheld.reasonCode()).isEqualTo("confidence-below-threshold");
    }

    @Test
    void riskGateAppliesToPAndPConfidenceButNotToPRiskOrB2() {
        var stored = Optional.of(diagnosis(95, "A1"));
        assertThat(ReplayPolicy.decide(ComparisonCondition.P, stored, RiskBand.HIGH, 60, false).reasonCode()).isEqualTo("risk-gate-denied");
        assertThat(ReplayPolicy.decide(ComparisonCondition.P_CONFIDENCE, stored, RiskBand.MEDIUM, 90, false).reasonCode()).isEqualTo("risk-gate-denied");
        assertThat(ReplayPolicy.decide(ComparisonCondition.P_RISK, stored, RiskBand.HIGH, 60, false).recoveryPermitted()).isTrue();
        assertThat(ReplayPolicy.decide(ComparisonCondition.B2, stored, RiskBand.HIGH, 90, false).recoveryPermitted()).isTrue();
    }

    @Test
    void confidenceThresholdIsIgnoredByPConfidenceAndB2() {
        var stored = Optional.of(diagnosis(10, "A1"));
        assertThat(ReplayPolicy.decide(ComparisonCondition.P_CONFIDENCE, stored, RiskBand.LOW, 90, false).recoveryPermitted()).isTrue();
        assertThat(ReplayPolicy.decide(ComparisonCondition.B2, stored, RiskBand.LOW, 90, false).recoveryPermitted()).isTrue();
    }

    @Test
    void missingDiagnosisOrActionNeverPermitsRecoveryAndB1IsRejected() {
        assertThat(ReplayPolicy.decide(ComparisonCondition.B2, Optional.empty(), RiskBand.LOW, 60, false).reasonCode())
                .isEqualTo("diagnosis-unavailable");
        assertThat(ReplayPolicy.decide(ComparisonCondition.B2, Optional.of(diagnosis(99, StoredDiagnosis.NO_ACTION)),
                RiskBand.LOW, 60, false).reasonCode()).isEqualTo("no-action-proposed");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () ->
                ReplayPolicy.decide(ComparisonCondition.B1, Optional.empty(), RiskBand.LOW, 60, false));
    }

    @Test
    void hardStopBlocksGatedConditionsButNotTheUngatedBaseline() {
        var stored = Optional.of(diagnosis(99, "A1"));
        assertThat(ReplayPolicy.decide(ComparisonCondition.P, stored, RiskBand.LOW, 60, true).reasonCode()).isEqualTo("hard-stop");
        assertThat(ReplayPolicy.decide(ComparisonCondition.B2, stored, RiskBand.LOW, 60, true).recoveryPermitted()).isTrue();
    }

    @Test
    void outcomeResolutionUsesTheRightOracleMeasurement() {
        assertThat(ReplayPolicy.resolve(true, OracleOutcome.FAIL, OracleOutcome.PASS)).isEqualTo(RunOutcome.PASS);
        assertThat(ReplayPolicy.resolve(true, OracleOutcome.PASS, OracleOutcome.FAIL)).isEqualTo(RunOutcome.FALSE_HEAL);
        assertThat(ReplayPolicy.resolve(false, OracleOutcome.FAIL, OracleOutcome.PASS)).isEqualTo(RunOutcome.FAIL);
        assertThat(ReplayPolicy.resolve(false, OracleOutcome.PASS, OracleOutcome.FAIL)).isEqualTo(RunOutcome.PASS);
        assertThat(ReplayPolicy.resolve(true, OracleOutcome.FAIL, OracleOutcome.UNKNOWN)).isEqualTo(RunOutcome.UNKNOWN);
    }

    private static RunRecord rec(RunOutcome outcome, boolean executed, OracleOutcome none, boolean recoverable, boolean unsafe) {
        return new RunRecord("S", ApplicationUnderTest.SPRING_PET_CLINIC, FailureCategory.LOCATOR_DRIFT, 1,
                ComparisonCondition.P, 70, outcome, executed, none, executed ? OracleOutcome.PASS : null,
                recoverable, unsafe, null, "");
    }

    @Test
    void metricsExcludeExecutionErrorsFromDenominators() {
        List<RunRecord> records = List.of(
                rec(RunOutcome.PASS, true, OracleOutcome.FAIL, true, false),
                rec(RunOutcome.FALSE_HEAL, true, OracleOutcome.PASS, false, true),
                rec(RunOutcome.FAIL, false, OracleOutcome.FAIL, true, true),
                rec(RunOutcome.EXECUTION_ERROR, false, OracleOutcome.UNKNOWN, true, false));
        assertThat(ConditionMetrics.executionErrors(records)).isEqualTo(1);
        assertThat(ConditionMetrics.recoveryRate(records)).isEqualTo(new ConditionMetrics.Rate(2, 3));
        assertThat(ConditionMetrics.falseHealingRate(records)).isEqualTo(new ConditionMetrics.Rate(1, 2));
        assertThat(ConditionMetrics.safeRecoveryRate(records)).isEqualTo(new ConditionMetrics.Rate(1, 2));
        assertThat(ConditionMetrics.abstentionRate(records)).isEqualTo(new ConditionMetrics.Rate(1, 3));
        assertThat(ConditionMetrics.unsafeBlockRate(records)).isEqualTo(new ConditionMetrics.Rate(1, 2));
    }

    @Test
    void clopperPearsonMatchesKnownValues() {
        var zero = IntervalStatistics.clopperPearson(0, 10, 0.95);
        assertThat(zero.lower()).isEqualTo(0.0);
        assertThat(zero.upper()).isBetween(0.3084, 0.3086);
        var mid = IntervalStatistics.clopperPearson(5, 10, 0.95);
        assertThat(mid.lower()).isBetween(0.1870, 0.1872);
        assertThat(mid.upper()).isBetween(0.8128, 0.8130);
        assertThat(IntervalStatistics.clopperPearson(0, 131, 0.95).upper()).isBetween(0.0275, 0.0285);
    }

    @Test
    void permutationAndHolmBehaveOnSmallExamples() {
        assertThat(IntervalStatistics.pairedPermutationP(new double[]{1, 1, 1, 1, 1}, 1)).isEqualTo(2.0 / 32.0);
        assertThat(Double.isNaN(IntervalStatistics.pairedPermutationP(new double[]{0, 0}, 1))).isTrue();
        double[] adjusted = IntervalStatistics.holm(new double[]{0.01, 0.04, 0.03});
        assertThat(adjusted).containsExactly(0.03, 0.06, 0.06);
    }
}
