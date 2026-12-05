package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovedRiskFactsBinderTest {
    @Test
    void bindsOnlyApprovedFactsToASeparateRunDirectory() throws Exception {
        Path reviewDirectory = Files.createTempDirectory("approved-review-");
        Path reviewEvidence = reviewDirectory.resolve("events.jsonl");
        Files.writeString(reviewEvidence, "{}\n");
        Path review = reviewDirectory.resolve("risk-facts-review.properties");
        Files.writeString(review, """
                review.status=APPROVED
                reviewer=Raheel Ahmed
                reviewedAt=2026-12-03T16:00:00+05:00
                risk.fact.targetAmbiguity=SINGLE_INTENT_MATCH
                risk.fact.evidenceConflict=SOURCES_AGREE
                risk.fact.actionImpact=READ_ONLY_IDEMPOTENT_RESETTABLE
                risk.fact.sideEffectSignal=EXPECTED_INTACT
                risk.fact.source.TARGET_AMBIGUITY=events.jsonl
                risk.fact.source.EVIDENCE_CONFLICT=events.jsonl
                risk.fact.source.ACTION_IMPACT_OR_REVERSIBILITY=events.jsonl
                risk.fact.source.REGRESSION_OR_SIDE_EFFECT_SIGNAL=events.jsonl
                """);
        Path target = Files.createTempDirectory("measurement-run-");
        Files.copy(reviewEvidence, target.resolve("events.jsonl"));

        Path bound = new ApprovedRiskFactsBinder().bind(review, target);

        assertThat(bound).isRegularFile();
        assertThat(new RiskEvidenceLoader().load(bound).evidenceComplete()).isTrue();
        assertThat(Files.readString(bound)).contains("risk.TARGET_AMBIGUITY.score=0");
    }
}
