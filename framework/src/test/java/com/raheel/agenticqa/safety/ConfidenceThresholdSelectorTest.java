package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfidenceThresholdSelectorTest {
    private final ConfidenceThresholdSelector selector = new ConfidenceThresholdSelector();

    @Test
    void selectsLowestFalseHealingThenGreaterCoverageAndFreezesExplicitly() {
        var selection = selector.select(List.of(
                new ConfidenceThresholdSelector.ThresholdEvaluation(60, 10, 1, 8),
                new ConfidenceThresholdSelector.ThresholdEvaluation(70, 8, 0, 5),
                new ConfidenceThresholdSelector.ThresholdEvaluation(80, 5, 0, 7),
                new ConfidenceThresholdSelector.ThresholdEvaluation(90, 0, 0, 0)));

        assertThat(selection.thresholdPercent()).isEqualTo(80);
        assertThat(selection.frozen()).isFalse();
        assertThat(selector.freeze(selection).frozen()).isTrue();
    }

    @Test
    void excludesUndefinedZeroAttemptRatesAndRejectsNoMeasuredCandidate() {
        var selection = selector.select(List.of(
                new ConfidenceThresholdSelector.ThresholdEvaluation(60, 0, 0, 9),
                new ConfidenceThresholdSelector.ThresholdEvaluation(70, 2, 1, 1)));
        assertThat(selection.thresholdPercent()).isEqualTo(70);
        assertThatThrownBy(() -> selector.select(List.of(
                new ConfidenceThresholdSelector.ThresholdEvaluation(80, 0, 0, 0))))
                .isInstanceOf(IllegalStateException.class);
    }
}
