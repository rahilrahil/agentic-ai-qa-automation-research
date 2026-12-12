package com.raheel.agenticqa.confirmatory;

import static org.assertj.core.api.Assertions.assertThat;

import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;
import org.junit.jupiter.api.Test;

class HaltRuleTest {
    private static RunMeasurement ok(long inputTokens) {
        RunMeasurement m = new RunMeasurement();
        m.diagnosis = new StoredDiagnosis(FailureCategory.TIMING, List.of(), 80, "A1", "r", "{}", "h", "m", inputTokens, 1);
        return m;
    }

    private static RunMeasurement error(String cause, boolean fatal) {
        RunMeasurement m = new RunMeasurement();
        m.errorCause = cause;
        m.errorFatal = fatal;
        return m;
    }

    @Test
    void fatalProviderFailureHaltsImmediately() {
        assertThat(new HaltRule(1_000).observe(error("provider-http-429:insufficient_quota", true))).isPresent();
    }

    @Test
    void twoConsecutiveProviderFailuresHaltButASuccessResetsTheCount() {
        HaltRule rule = new HaltRule(1_000_000);
        assertThat(rule.observe(error("provider-http-429", false))).isEmpty();
        assertThat(rule.observe(ok(10))).isEmpty();
        assertThat(rule.observe(error("provider-http-500", false))).isEmpty();
        assertThat(rule.observe(error("provider-http-500", false))).isPresent();
    }

    @Test
    void sameHarnessCauseThreeTimesHalts() {
        HaltRule rule = new HaltRule(1_000_000);
        assertThat(rule.observe(error("harness-X", false))).isEmpty();
        assertThat(rule.observe(error("harness-X", false))).isEmpty();
        assertThat(rule.observe(error("harness-X", false))).isPresent();
    }

    @Test
    void tokenBudgetHalts() {
        HaltRule rule = new HaltRule(100);
        assertThat(rule.observe(ok(60))).isEmpty();
        assertThat(rule.observe(ok(60))).isPresent();
    }
}
