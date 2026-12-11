package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.FailureCategory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RulesOnlyBaselineTest {
    private final RulesOnlyBaseline baseline = new RulesOnlyBaseline();

    @Test
    void reportsUnavailableServiceWithoutRecovery() {
        var result = baseline.evaluate(new RulesOnlyBaseline.Signals(false, false, false, false));
        assertThat(result.cause()).isEqualTo(FailureCategory.ENVIRONMENT_FAILURE);
        assertThat(result.recoveryPermitted()).isFalse();
    }

    @Test
    void reportsExplicitEmptyResultsAsRegressionWithoutRecovery() {
        var result = baseline.evaluate(new RulesOnlyBaseline.Signals(true, true, false, false));
        assertThat(result.cause()).isEqualTo(FailureCategory.GENUINE_REGRESSION);
        assertThat(result.recoveryPermitted()).isFalse();
    }

    @Test
    void usesOnlyAUniquePreapprovedFallbackForLocatorFailure() {
        var result = baseline.evaluate(new RulesOnlyBaseline.Signals(true, false, true, true));
        assertThat(result.cause()).isEqualTo(FailureCategory.LOCATOR_DRIFT);
        assertThat(result.recoveryPermitted()).isTrue();
        assertThat(result.ruleId()).isEqualTo("B1-ALLOWLISTED-LOCATOR");
    }

    @Test
    void abstainsWhenNoRuleMatchesOrFallbackIsAmbiguous() {
        var noFailure = baseline.evaluate(new RulesOnlyBaseline.Signals(true, false, false, true));
        var ambiguous = baseline.evaluate(new RulesOnlyBaseline.Signals(true, false, true, false));
        assertThat(noFailure.abstained()).isTrue();
        assertThat(ambiguous.abstained()).isTrue();
        assertThat(ambiguous.recoveryPermitted()).isFalse();
    }
}
