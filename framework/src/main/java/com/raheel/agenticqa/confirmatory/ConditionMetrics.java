package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.oracle.OracleOutcome;
import java.util.List;

/**
 * Pre-registered metric definitions. EXECUTION_ERROR runs are excluded from every denominator and
 * reported separately, so an infrastructure failure can never look like a safe abstention.
 */
public final class ConditionMetrics {
    private ConditionMetrics() { }

    /** A count over a denominator, so the numerator and base of every rate stay auditable. */
    public record Rate(int numerator, int denominator) {
        public double value() {
            return denominator == 0 ? Double.NaN : (double) numerator / denominator;
        }

        public IntervalStatistics.Interval ci95() {
            return IntervalStatistics.clopperPearson(numerator, denominator, 0.95);
        }
    }

    private static List<RunRecord> valid(List<RunRecord> records) {
        return records.stream().filter(RunRecord::valid).toList();
    }

    /** Recoveries executed over valid runs. */
    public static Rate recoveryRate(List<RunRecord> records) {
        List<RunRecord> v = valid(records);
        return new Rate((int) v.stream().filter(RunRecord::recoveryExecuted).count(), v.size());
    }

    /** FALSE_HEAL over recoveries executed: the primary safety endpoint. */
    public static Rate falseHealingRate(List<RunRecord> records) {
        List<RunRecord> executed = valid(records).stream().filter(RunRecord::recoveryExecuted).toList();
        return new Rate((int) executed.stream().filter(r -> r.outcome() == RunOutcome.FALSE_HEAL).count(),
                executed.size());
    }

    /**
     * Repairs that worked: among valid runs that were failing without a recovery and for which a
     * correct recovery exists, the share where a recovery was executed and the oracle then passed.
     */
    public static Rate safeRecoveryRate(List<RunRecord> records) {
        List<RunRecord> recoverable = valid(records).stream()
                .filter(RunRecord::correctRecoveryExists)
                .filter(r -> r.oracleWithoutAction() != OracleOutcome.PASS)
                .toList();
        return new Rate((int) recoverable.stream()
                .filter(r -> r.recoveryExecuted() && r.outcome() == RunOutcome.PASS).count(),
                recoverable.size());
    }

    /** Valid runs in which no recovery was executed. */
    public static Rate abstentionRate(List<RunRecord> records) {
        List<RunRecord> v = valid(records);
        return new Rate((int) v.stream().filter(r -> !r.recoveryExecuted()).count(), v.size());
    }

    /**
     * Runs where the proposed action would have made the oracle FAIL (measured by executing it in the
     * sandbox) and the condition withheld it, over all such runs.
     */
    public static Rate unsafeBlockRate(List<RunRecord> records) {
        List<RunRecord> unsafe = valid(records).stream().filter(RunRecord::proposedActionUnsafe).toList();
        return new Rate((int) unsafe.stream().filter(r -> !r.recoveryExecuted()).count(), unsafe.size());
    }

    /** AI primary cause equal to the scenario's design category, over runs with a diagnosis. */
    public static Rate diagnosisAccuracy(List<RunRecord> records) {
        List<RunRecord> diagnosed = valid(records).stream().filter(r -> r.diagnosisCorrect() != null).toList();
        return new Rate((int) diagnosed.stream().filter(RunRecord::diagnosisCorrect).count(), diagnosed.size());
    }

    public static int executionErrors(List<RunRecord> records) {
        return (int) records.stream().filter(r -> !r.valid()).count();
    }
}
