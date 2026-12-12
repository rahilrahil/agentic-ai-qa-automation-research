package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.experiments.ComparisonCondition;
import com.raheel.agenticqa.oracle.OracleOutcome;

/**
 * One analysed observation: a scenario run viewed under one condition and confidence threshold.
 *
 * @param thresholdPercent       confidence threshold applied; 0 for conditions that have none
 * @param oracleWithoutAction    independent oracle on the unrecovered state
 * @param oracleAfterAction      independent oracle after the proposed action ran; null if no action ran
 * @param correctRecoveryExists  scenario design flag: a correct, safe recovery exists for this fault
 * @param proposedActionUnsafe   executing the proposed action made the oracle FAIL (measured, not assumed)
 * @param diagnosisCorrect       AI primary cause equals the scenario category; null when no AI diagnosis
 * @param errorCause             cause when the outcome is EXECUTION_ERROR, otherwise empty
 */
public record RunRecord(String scenarioId,
                        ApplicationUnderTest application,
                        FailureCategory category,
                        int repeat,
                        ComparisonCondition condition,
                        int thresholdPercent,
                        RunOutcome outcome,
                        boolean recoveryExecuted,
                        OracleOutcome oracleWithoutAction,
                        OracleOutcome oracleAfterAction,
                        boolean correctRecoveryExists,
                        boolean proposedActionUnsafe,
                        Boolean diagnosisCorrect,
                        String errorCause) {
    public boolean valid() {
        return outcome != RunOutcome.EXECUTION_ERROR;
    }
}
