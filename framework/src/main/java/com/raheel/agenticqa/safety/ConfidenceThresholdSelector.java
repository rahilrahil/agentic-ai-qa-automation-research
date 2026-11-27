package com.raheel.agenticqa.safety;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Applies the supervisor-approved pilot rule for choosing a recovery-confidence
 * threshold. It does not choose or freeze a value until measured pilot results
 * are supplied.
 */
public final class ConfidenceThresholdSelector {
    public static final List<Integer> APPROVED_CANDIDATES = List.of(60, 70, 80, 90);

    public ThresholdSelection select(List<ThresholdEvaluation> evaluations) {
        Objects.requireNonNull(evaluations, "evaluations is required");
        if (evaluations.isEmpty()) {
            throw new IllegalArgumentException("At least one threshold evaluation is required");
        }
        if (evaluations.stream().anyMatch(evaluation -> !APPROVED_CANDIDATES.contains(evaluation.thresholdPercent()))) {
            throw new IllegalArgumentException("Only approved threshold candidates may be evaluated");
        }
        var eligible = evaluations.stream()
                .filter(evaluation -> evaluation.recoveryAttempts() > 0)
                .min(Comparator.comparingDouble(ThresholdEvaluation::falseHealingRate)
                        .thenComparing(Comparator.comparingInt(ThresholdEvaluation::eligibleCaseCoverage).reversed())
                        .thenComparing(Comparator.comparingInt(ThresholdEvaluation::thresholdPercent).reversed()));
        if (eligible.isEmpty()) {
            throw new IllegalStateException("No threshold has a defined false-healing rate");
        }
        return new ThresholdSelection(eligible.get().thresholdPercent(), false,
                "Selected from measured development/pilot results; freeze is a separate explicit step");
    }

    public ThresholdSelection freeze(ThresholdSelection selection) {
        Objects.requireNonNull(selection, "selection is required");
        if (selection.thresholdPercent() < 0) {
            throw new IllegalArgumentException("A selected threshold is required before freeze");
        }
        return new ThresholdSelection(selection.thresholdPercent(), true, "Frozen before held-out testing");
    }

    public record ThresholdEvaluation(int thresholdPercent, int recoveryAttempts,
                                      int falseHealingCount, int eligibleCaseCoverage) {
        public ThresholdEvaluation {
            if (!APPROVED_CANDIDATES.contains(thresholdPercent)) {
                throw new IllegalArgumentException("Unsupported threshold candidate");
            }
            if (recoveryAttempts < 0 || falseHealingCount < 0 || falseHealingCount > recoveryAttempts
                    || eligibleCaseCoverage < 0) {
                throw new IllegalArgumentException("Threshold measurements are invalid");
            }
        }

        public double falseHealingRate() {
            if (recoveryAttempts == 0) {
                throw new IllegalStateException("False-healing rate is undefined without recovery attempts");
            }
            return (double) falseHealingCount / recoveryAttempts;
        }
    }

    public record ThresholdSelection(int thresholdPercent, boolean frozen, String explanation) {
        public ThresholdSelection {
            if (thresholdPercent < 0 || thresholdPercent > 100) {
                throw new IllegalArgumentException("thresholdPercent must be between 0 and 100");
            }
            if (explanation == null || explanation.isBlank()) {
                throw new IllegalArgumentException("explanation is required");
            }
        }
    }
}
