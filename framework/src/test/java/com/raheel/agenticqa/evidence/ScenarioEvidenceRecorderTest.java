package com.raheel.agenticqa.evidence;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioEvidenceRecorderTest {
    @Test
    void writesOrderedRedactedEventsAndFinalResult() throws Exception {
        var root = Files.createTempDirectory("evidence-test");
        var recorder = new ScenarioEvidenceRecorder(root, "Checkout / Apple");
        recorder.record("INPUT", "card input", java.util.Map.of("value", "password=secret card=4111111111111111"));
        recorder.finish("PASSED", null, null);

        String events = Files.readString(recorder.eventsFile());
        String result = Files.readString(recorder.resultFile());
        assertThat(events).contains("\"sequence\":1").contains("[REDACTED]")
                .doesNotContain("secret").doesNotContain("4111111111111111");
        assertThat(result).contains("\"status\" : \"PASSED\"");
    }
}
