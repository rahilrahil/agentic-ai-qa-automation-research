package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.safety.RiskAssessment;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComparisonOrchestratorTest {
    private final ComparisonOrchestrator orchestrator = new ComparisonOrchestrator();
    private final RiskAssessment lowRisk = new RiskAssessment(Map.of(), 0,
            RiskAssessment.RiskBand.LOW, true, "approved evidence");
    private final RiskAssessment unknownRisk = new RiskAssessment(Map.of(), 0,
            RiskAssessment.RiskBand.UNKNOWN, false, "missing evidence");

    @Test
    void fullPRequiresCompleteRiskEvidenceAndKeepsHardStops() {
        var policy = orchestrator.validate(ComparisonCondition.P, "pilot", false, lowRisk);
        assertThat(policy.hardStopsActive()).isTrue();
        assertThat(policy.riskGateActive()).isTrue();
        assertThat(policy.confidenceThresholdActive()).isTrue();
    }

    @Test
    void riskGatedConditionRejectsUnknownRisk() {
        assertThatThrownBy(() -> orchestrator.validate(ComparisonCondition.P, "pilot", false, unknownRisk))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("complete evidence");
    }

    @Test
    void b2RequiresSandboxAndKeepsPlatformInterlockBoundary() {
        assertThatThrownBy(() -> orchestrator.validate(ComparisonCondition.B2, "pilot", false, unknownRisk))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sandbox");
        var policy = orchestrator.validate(ComparisonCondition.B2, "pilot", true, unknownRisk);
        assertThat(policy.hardStopsActive()).isFalse();
        assertThat(policy.sandboxRequired()).isTrue();
    }

    @Test
    void ablationsHaveConfirmedPlacement() {
        var risk = orchestrator.validate(ComparisonCondition.P_RISK, "development", false, unknownRisk);
        var confidence = orchestrator.validate(ComparisonCondition.P_CONFIDENCE, "development", false, lowRisk);
        var rules = orchestrator.validate(ComparisonCondition.B1, "development", false, unknownRisk);
        assertThat(risk.hardStopsActive()).isTrue();
        assertThat(risk.riskGateActive()).isFalse();
        assertThat(confidence.confidenceThresholdActive()).isFalse();
        assertThat(rules.rationale()).contains("rules-only");
    }

    @Test
    void heldOutValidationRejectsMissingOrChangedFrozenConfiguration() throws Exception {
        Path manifest = Files.createTempFile("frozen-settings", ".manifest");
        Map<String, String> settings = Map.of("condition", "P", "threshold", "60");
        com.raheel.agenticqa.config.FrozenConfigurationGuard.freeze(settings, manifest);

        var policy = orchestrator.validateHeldOut(ComparisonCondition.P, manifest, settings,
                false, lowRisk);
        assertThat(policy.condition()).isEqualTo(ComparisonCondition.P);
        assertThatThrownBy(() -> orchestrator.validateHeldOut(ComparisonCondition.P, manifest,
                Map.of("condition", "P", "threshold", "70"), false, lowRisk))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("differs");
    }
}
