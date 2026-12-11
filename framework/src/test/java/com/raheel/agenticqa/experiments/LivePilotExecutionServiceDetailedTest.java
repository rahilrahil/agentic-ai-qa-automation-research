package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.agent.DiagnosisOutcome;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.oracle.OracleResult;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import com.raheel.agenticqa.safety.SafetyDecision;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LivePilotExecutionServiceDetailedTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void retainsFiveCompletePhaseRecordsForOnePilotSlot() throws Exception {
        var slot = ScenarioMatrix.create(DatasetGroup.PILOT).get(0);
        Path basic = temporaryDirectory.resolve("basic");
        Path detailed = temporaryDirectory.resolve("detailed");
        var service = new LivePilotExecutionService(new ScenarioRunStore(),
                Clock.fixed(Instant.parse("2026-12-02T00:00:00Z"), ZoneOffset.UTC));

        var run = service.executeDetailed(java.util.List.of(slot), basic, detailed,
                (ignored, repeat) -> new PilotCasePipeline.PhaseCallbacks(
                        () -> {}, () -> {}, () -> DiagnosisOutcome.abstained("pilot-test-abstention"),
                        ignoredDiagnosis -> new SafetyDecision(false, "abstained", "No recovery after abstention"),
                        ignoredDecision -> new BoundedRecoveryExecutor.RecoveryResult(false, "not-attempted", "Not attempted"),
                        () -> new OracleResult(OracleOutcome.PASS, "postcondition checked"),
                        () -> {}, () -> {}));

        assertThat(run.persistedRepeatCount()).isEqualTo(5);
        assertThat(Files.list(detailed).count()).isEqualTo(5);
        assertThat(Files.list(detailed).allMatch(path -> {
            try { return Files.readString(path).contains("pilot-execution-v3"); }
            catch (Exception exception) { return false; }
        })).isTrue();
    }
}
