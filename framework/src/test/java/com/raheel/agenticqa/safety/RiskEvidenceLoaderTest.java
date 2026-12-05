package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEvidenceLoaderTest {
    @Test
    void missingFileFailsClosedWithoutInventingScores() {
        RiskAssessment result = new RiskEvidenceLoader().load(Path.of("target", "missing-risk-evidence.properties"));
        assertThat(result.evidenceComplete()).isFalse();
        assertThat(result.band()).isEqualTo(RiskAssessment.RiskBand.UNKNOWN);
    }

    @Test
    void completeEvidenceProducesValidatedRiskAssessment() throws Exception {
        Path file = Files.createTempFile("risk-evidence-", ".properties");
        Files.writeString(file, """
                risk.TARGET_AMBIGUITY.score=0
                risk.TARGET_AMBIGUITY.source=DOM snapshot
                risk.TARGET_AMBIGUITY.evidence=single target identified in DOM evidence
                risk.EVIDENCE_CONFLICT.score=0
                risk.EVIDENCE_CONFLICT.source=browser and service status
                risk.EVIDENCE_CONFLICT.evidence=browser and service evidence agree
                risk.ACTION_IMPACT_OR_REVERSIBILITY.score=1
                risk.ACTION_IMPACT_OR_REVERSIBILITY.source=approved recovery definition
                risk.ACTION_IMPACT_OR_REVERSIBILITY.evidence=bounded reversible locator action
                risk.REGRESSION_OR_SIDE_EFFECT_SIGNAL.score=0
                risk.REGRESSION_OR_SIDE_EFFECT_SIGNAL.source=permitted run evidence
                risk.REGRESSION_OR_SIDE_EFFECT_SIGNAL.evidence=no side-effect signal in permitted evidence
                """);
        RiskAssessment result = new RiskEvidenceLoader().load(file);
        assertThat(result.evidenceComplete()).isTrue();
        assertThat(result.total()).isEqualTo(1);
        assertThat(result.band()).isEqualTo(RiskAssessment.RiskBand.LOW);
        Files.deleteIfExists(file);
    }

    @Test
    void invalidScoreFailsClosed() throws Exception {
        Path file = Files.createTempFile("risk-evidence-invalid-", ".properties");
        Files.writeString(file, "risk.TARGET_AMBIGUITY.score=3\n"
                + "risk.TARGET_AMBIGUITY.source=DOM\n"
                + "risk.TARGET_AMBIGUITY.evidence=invalid score test\n");
        RiskAssessment result = new RiskEvidenceLoader().load(file);
        assertThat(result.evidenceComplete()).isFalse();
        assertThat(result.band()).isEqualTo(RiskAssessment.RiskBand.UNKNOWN);
        Files.deleteIfExists(file);
    }
}
