package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RiskEvidenceScorerTest {
    @Test
    void appliesProposalOrdinalMappingWithSources() {
        var facts = new RiskEvidenceFacts(
                RiskEvidenceFacts.TargetAmbiguity.ONE_LEADING_PLAUSIBLE,
                RiskEvidenceFacts.EvidenceConflict.INCOMPLETE_NOT_CONTRADICTORY,
                RiskEvidenceFacts.ActionImpact.STATE_CHANGING_REVERSIBLE,
                RiskEvidenceFacts.SideEffectSignal.DIRECT_WRONG_BEHAVIOR_OR_SIDE_EFFECT);
        var sources = Map.of(
                RiskFactor.TARGET_AMBIGUITY, "dom.json",
                RiskFactor.EVIDENCE_CONFLICT, "events.jsonl",
                RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, "reset.md",
                RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, "step-error.json");
        var scored = new RiskEvidenceScorer().score(facts, sources);
        assertThat(scored.get(RiskFactor.TARGET_AMBIGUITY).score()).isEqualTo(1);
        assertThat(scored.get(RiskFactor.EVIDENCE_CONFLICT).score()).isEqualTo(1);
        assertThat(scored.get(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY).score()).isEqualTo(1);
        assertThat(scored.get(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL).score()).isEqualTo(2);
    }

    @Test
    void missingSourceFailsClosed() {
        var facts = new RiskEvidenceFacts(
                RiskEvidenceFacts.TargetAmbiguity.SINGLE_INTENT_MATCH,
                RiskEvidenceFacts.EvidenceConflict.SOURCES_AGREE,
                RiskEvidenceFacts.ActionImpact.READ_ONLY_IDEMPOTENT_RESETTABLE,
                RiskEvidenceFacts.SideEffectSignal.EXPECTED_INTACT);
        assertThatThrownBy(() -> new RiskEvidenceScorer().score(facts, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
