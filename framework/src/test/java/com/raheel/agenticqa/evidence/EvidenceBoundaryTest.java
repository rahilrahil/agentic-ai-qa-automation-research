package com.raheel.agenticqa.evidence;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvidenceBoundaryTest {
    @Test
    void countsUnavailableChecksAndRejectsTheThirdRequest() {
        EvidenceCheckBudget budget = new EvidenceCheckBudget();

        assertThat(budget.request(DiagnosticCheck.DOM_ACCESSIBILITY, Optional::<String>empty)).isEmpty();
        assertThat(budget.request(DiagnosticCheck.SCREENSHOT, Optional::<String>empty)).isEmpty();
        assertThat(budget.usedChecks()).isEqualTo(2);
        assertThatThrownBy(() -> budget.request(DiagnosticCheck.CONSOLE_ERROR_LOG, Optional::<String>empty))
                .isInstanceOf(EvidenceCheckBudget.CheckLimitExceededException.class);
    }

    @Test
    void redactsSecretsAndHiddenExperimentData() {
        String sanitized = EvidenceSanitizer.sanitize(
                "apiKey=secret password=pw ground_truth=LOCATOR_DRIFT");

        assertThat(sanitized).doesNotContain("secret", "pw", "LOCATOR_DRIFT");
        assertThat(sanitized).contains("[REDACTED]", "[HIDDEN]");
    }
}
