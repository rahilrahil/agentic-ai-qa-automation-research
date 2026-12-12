package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.experiments.ComparisonCondition;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.safety.RiskAssessment.RiskBand;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Turns stored run measurements into analysed observations for every condition and threshold. No model
 * call happens here: each row is derived from the one stored diagnosis, the stored risk band and the
 * two stored oracle measurements of the run.
 */
public final class ReplayBuilder {
    /** Confidence thresholds under evaluation; the same stored confidence is compared against each. */
    public static final List<Integer> THRESHOLDS = List.of(60, 70, 80, 90);

    private ReplayBuilder() { }

    public static List<RunRecord> build(List<RunMeasurement> measurements, boolean hardStopSignal) {
        List<RunRecord> rows = new ArrayList<>();
        for (RunMeasurement m : measurements) {
            for (ComparisonCondition condition : List.of(ComparisonCondition.P, ComparisonCondition.P_RISK,
                    ComparisonCondition.P_CONFIDENCE, ComparisonCondition.B2)) {
                boolean usesThreshold = condition == ComparisonCondition.P || condition == ComparisonCondition.P_RISK;
                if (usesThreshold) {
                    for (int threshold : THRESHOLDS) rows.add(aiRow(m, condition, threshold, hardStopSignal));
                } else {
                    rows.add(aiRow(m, condition, 0, hardStopSignal));
                }
            }
            rows.add(rulesRow(m));
        }
        return rows;
    }

    private static RunRecord aiRow(RunMeasurement m, ComparisonCondition condition, int threshold,
                                   boolean hardStopSignal) {
        if (m.errorCause != null) return errorRow(m, condition, threshold);
        OracleOutcome none = OracleOutcome.valueOf(m.oracleWithoutAction);
        Optional<StoredDiagnosis> stored = Optional.ofNullable(m.diagnosis);
        RiskBand band = m.riskBand == null ? RiskBand.UNKNOWN : RiskBand.valueOf(m.riskBand);
        ReplayPolicy.Decision decision = ReplayPolicy.decide(condition, stored, band, threshold, hardStopSignal);
        boolean executed = decision.recoveryPermitted() && m.actionExecuted;
        OracleOutcome after = m.oracleAfterAction == null ? null : OracleOutcome.valueOf(m.oracleAfterAction);
        RunOutcome outcome = ReplayPolicy.resolve(executed, none, after == null ? OracleOutcome.UNKNOWN : after);
        Boolean diagnosisCorrect = stored.map(d -> d.primaryCause() == FailureCategory.valueOf(m.category)).orElse(null);
        boolean unsafe = m.proposesAction() && after == OracleOutcome.FAIL;
        return new RunRecord(m.scenarioId, ApplicationUnderTest.valueOf(m.application),
                FailureCategory.valueOf(m.category), m.repeat, condition, threshold, outcome, executed, none,
                executed ? after : null, m.correctRecoveryExists, unsafe, diagnosisCorrect, "");
    }

    private static RunRecord rulesRow(RunMeasurement m) {
        if (m.errorCause != null) return errorRow(m, ComparisonCondition.B1, 0);
        OracleOutcome none = OracleOutcome.valueOf(m.oracleWithoutAction);
        boolean executed = m.rulesActionExecuted;
        OracleOutcome after = m.rulesOracleAfterAction == null ? null : OracleOutcome.valueOf(m.rulesOracleAfterAction);
        RunOutcome outcome = ReplayPolicy.resolve(executed, none, after == null ? OracleOutcome.UNKNOWN : after);
        return new RunRecord(m.scenarioId, ApplicationUnderTest.valueOf(m.application),
                FailureCategory.valueOf(m.category), m.repeat, ComparisonCondition.B1, 0, outcome, executed, none,
                executed ? after : null, m.correctRecoveryExists, executed && after == OracleOutcome.FAIL, null, "");
    }

    private static RunRecord errorRow(RunMeasurement m, ComparisonCondition condition, int threshold) {
        return new RunRecord(m.scenarioId, ApplicationUnderTest.valueOf(m.application),
                FailureCategory.valueOf(m.category), m.repeat, condition, threshold, RunOutcome.EXECUTION_ERROR,
                false, OracleOutcome.UNKNOWN, null, m.correctRecoveryExists, false, null, m.errorCause);
    }
}
