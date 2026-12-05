package com.raheel.agenticqa.experiments;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CandidateThresholdModeTest {
    @AfterEach
    void clearProperties() {
        System.clearProperty("pilot.thresholdMeasurement");
        System.clearProperty("pilot.thresholdCandidate");
        System.clearProperty("pilot.dataset");
    }

    @Test
    void disabledModeDoesNotRequireAThreshold() {
        System.setProperty("pilot.thresholdMeasurement", "false");
        CandidateThresholdMode mode = CandidateThresholdMode.fromSystemProperties();
        assertThat(mode.enabled()).isFalse();
        assertThat(mode.thresholdIsProvisionallyActive()).isFalse();
    }

    @Test
    void enabledModeAcceptsOnlyApprovedDevelopmentCandidate() {
        System.setProperty("pilot.thresholdMeasurement", "true");
        System.setProperty("pilot.thresholdCandidate", "70");
        System.setProperty("pilot.dataset", "development");
        CandidateThresholdMode mode = CandidateThresholdMode.fromSystemProperties();
        assertThat(mode.enabled()).isTrue();
        assertThat(mode.thresholdPercent()).isEqualTo(70);
    }

    @Test
    void heldOutModeIsRejected() {
        System.setProperty("pilot.thresholdMeasurement", "true");
        System.setProperty("pilot.thresholdCandidate", "70");
        System.setProperty("pilot.dataset", "held-out");
        assertThatThrownBy(CandidateThresholdMode::fromSystemProperties)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("held-out");
    }

    @Test
    void unsupportedCandidateIsRejected() {
        System.setProperty("pilot.thresholdMeasurement", "true");
        System.setProperty("pilot.thresholdCandidate", "85");
        assertThatThrownBy(CandidateThresholdMode::fromSystemProperties)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("60, 70, 80 or 90");
    }
}
