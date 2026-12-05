package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ExecutionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PilotExecutionRecordStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void persistsAllPhaseSnapshotsAndRejectsOverwrite() throws Exception {
        Instant started = Instant.parse("2026-12-02T00:00:00Z");
        Instant completed = started.plusSeconds(2);
        var pipelineResult = new PilotCasePipeline.PilotCaseResult(
                ExecutionStatus.ABSTAINED,
                com.raheel.agenticqa.agent.DiagnosisOutcome.abstained("evidence-unavailable"),
                null, null, true, true, "oracle checked");
        var record = PilotExecutionRecord.fromPipeline("PILOT-ORANGEHRM-TIMING-LOGIN-001", 1,
                started, completed, "artifacts/results/example", pipelineResult,
                PilotExecutionRecord.ApiUsageSnapshot.unavailable());

        Path saved = new PilotExecutionRecordStore().save(temporaryDirectory, record);
        assertThat(saved).exists();
        assertThat(Files.readString(saved)).contains("pilot-execution-v1", "evidence-unavailable", "NOT_CAPTURED");
        assertThatThrownBy(() -> new PilotExecutionRecordStore().save(temporaryDirectory, record))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already exists");
    }
}
