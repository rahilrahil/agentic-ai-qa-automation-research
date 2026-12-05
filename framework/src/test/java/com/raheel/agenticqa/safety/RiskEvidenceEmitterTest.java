package com.raheel.agenticqa.safety;

import com.raheel.agenticqa.evidence.ScenarioEvidenceRecorder;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.EnumMap;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEvidenceEmitterTest {
    @Test
    void emitsOnlyExplicitValidatedFactorEvidence() throws Exception {
        var root = Files.createTempDirectory("risk-emitter-");
        try (var recorder = new ScenarioEvidenceRecorder(root, "scenario")) {
            var values = new EnumMap<RiskFactor, RiskEvidenceEmitter.FactorEvidence>(RiskFactor.class);
            values.put(RiskFactor.TARGET_AMBIGUITY,
                    new RiskEvidenceEmitter.FactorEvidence(0, "DOM snapshot", "one intent-matched target"));
            new RiskEvidenceEmitter().emit(recorder, values);
            recorder.finish("PASSED", null, null);
        }
        String events = Files.readString(Files.walk(root).filter(p -> p.getFileName().toString().equals("events.jsonl")).findFirst().orElseThrow());
        assertThat(events).contains("RISK_FACTOR_EVIDENCE", "TARGET_AMBIGUITY", "DOM snapshot");
        assertThat(events).doesNotContain("ORACLE", "GROUND_TRUTH");
    }
}
