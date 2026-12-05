package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class LiveRiskEvidenceCollectorTest {
    @Test
    void persistsOnlyPermittedEventsAndKeepsMissingScoresUnknown() throws Exception {
        var directory = Files.createTempDirectory("live-risk-evidence-");
        Files.writeString(directory.resolve("events.jsonl"), """
                {"type":"DOM_SNAPSHOT","path":"dom.json"}
                {"type":"ORACLE_RESULT","outcome":"PASS","hidden":"must-not-copy"}
                {"type":"RISK_FACTOR_EVIDENCE","factor":"TARGET_AMBIGUITY","score":0,"source":"DOM snapshot","statement":"one target"}
                """);
        var result = new LiveRiskEvidenceCollector().collectAndPersist(directory);
        assertThat(result.schemaVersion()).isEqualTo("risk-evidence-v1");
        assertThat(result.eventCounts()).containsEntry("DOM_SNAPSHOT", 1)
                .containsEntry("RISK_FACTOR_EVIDENCE", 1)
                .doesNotContainKey("ORACLE_RESULT");
        assertThat(result.factors()).anyMatch(f -> f.factor().equals("TARGET_AMBIGUITY")
                && f.score() == 0 && f.source().equals("DOM snapshot"));
        assertThat(result.factors()).anyMatch(f -> f.factor().equals("EVIDENCE_CONFLICT")
                && f.score() == null);
        assertThat(Files.isRegularFile(directory.resolve("risk-evidence.json"))).isTrue();
    }
}
