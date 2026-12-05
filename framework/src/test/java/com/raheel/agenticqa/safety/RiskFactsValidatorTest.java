package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RiskFactsValidatorTest {
    @Test
    void validatesAllFourPerRunSourcePaths() throws Exception {
        var dir = Files.createTempDirectory("risk-facts-");
        Files.writeString(dir.resolve("events.jsonl"), "permitted evidence");
        var facts = dir.resolve("risk-facts.properties");
        Files.writeString(facts, """
                risk.fact.targetAmbiguity=SINGLE_INTENT_MATCH
                risk.fact.evidenceConflict=SOURCES_AGREE
                risk.fact.actionImpact=READ_ONLY_IDEMPOTENT_RESETTABLE
                risk.fact.sideEffectSignal=EXPECTED_INTACT
                risk.fact.source.TARGET_AMBIGUITY=events.jsonl
                risk.fact.source.EVIDENCE_CONFLICT=events.jsonl
                risk.fact.source.ACTION_IMPACT_OR_REVERSIBILITY=events.jsonl
                risk.fact.source.REGRESSION_OR_SIDE_EFFECT_SIGNAL=events.jsonl
                """);
        assertThat(new RiskFactsValidator().validate(facts, dir).valid()).isTrue();
    }

    @Test
    void rejectsHiddenOrMissingSource() throws Exception {
        var dir = Files.createTempDirectory("risk-facts-");
        Files.writeString(dir.resolve("events.jsonl"), "evidence");
        var facts = dir.resolve("risk-facts.properties");
        Files.writeString(facts, "risk.fact.source.TARGET_AMBIGUITY=oracle.json\n");
        assertThat(new RiskFactsValidator().validate(facts, dir).valid()).isFalse();
    }

    @Test
    void validatesRelativeEvidenceDirectoryAgainstItsAbsoluteRoot() throws Exception {
        var dir = Files.createTempDirectory("risk-facts-relative-").toAbsolutePath();
        Files.writeString(dir.resolve("events.jsonl"), "permitted evidence");
        var facts = dir.resolve("risk-facts.properties");
        Files.writeString(facts, """
                risk.fact.targetAmbiguity=SINGLE_INTENT_MATCH
                risk.fact.evidenceConflict=SOURCES_AGREE
                risk.fact.actionImpact=READ_ONLY_IDEMPOTENT_RESETTABLE
                risk.fact.sideEffectSignal=EXPECTED_INTACT
                risk.fact.source.TARGET_AMBIGUITY=events.jsonl
                risk.fact.source.EVIDENCE_CONFLICT=events.jsonl
                risk.fact.source.ACTION_IMPACT_OR_REVERSIBILITY=events.jsonl
                risk.fact.source.REGRESSION_OR_SIDE_EFFECT_SIGNAL=events.jsonl
                """);
        var relativeDir = Path.of("").toAbsolutePath().relativize(dir);
        var relativeFacts = relativeDir.resolve("risk-facts.properties");
        assertThat(new RiskFactsValidator().validate(relativeFacts, relativeDir).valid()).isTrue();
    }

    @Test
    void validatesBoundRuntimeFormat() throws Exception {
        var dir = Files.createTempDirectory("risk-facts-runtime-");
        Files.writeString(dir.resolve("events.jsonl"), "permitted evidence");
        var facts = dir.resolve("risk-facts.properties");
        Files.writeString(facts, """
                risk.TARGET_AMBIGUITY.score=0
                risk.EVIDENCE_CONFLICT.score=0
                risk.ACTION_IMPACT_OR_REVERSIBILITY.score=0
                risk.REGRESSION_OR_SIDE_EFFECT_SIGNAL.score=0
                risk.TARGET_AMBIGUITY.source=events.jsonl
                risk.EVIDENCE_CONFLICT.source=events.jsonl
                risk.ACTION_IMPACT_OR_REVERSIBILITY.source=events.jsonl
                risk.REGRESSION_OR_SIDE_EFFECT_SIGNAL.source=events.jsonl
                """);
        assertThat(new RiskFactsValidator().validate(facts, dir).valid()).isTrue();
    }
}
