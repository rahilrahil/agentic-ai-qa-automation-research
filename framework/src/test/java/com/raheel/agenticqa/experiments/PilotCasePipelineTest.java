package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.agent.DiagnosisOutcome;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import com.raheel.agenticqa.safety.SafetyDecision;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class PilotCasePipelineTest {
    @Test
    void diagnosesExpectedScenarioFailureAndStillChecksOracle() {
        var diagnosed = new AtomicBoolean();
        var oracled = new AtomicBoolean();
        var reset = new AtomicBoolean();
        var result = new PilotCasePipeline().execute(new PilotCasePipeline.PhaseCallbacks(
                () -> {}, () -> { throw new PilotCasePipeline.ExpectedScenarioFailure("locator did not match", null); },
                () -> { diagnosed.set(true); return DiagnosisOutcome.abstained("uncertain"); },
                ignored -> { throw new AssertionError("decision after abstention"); },
                ignored -> { throw new AssertionError("recovery after abstention"); },
                () -> { oracled.set(true); return new com.raheel.agenticqa.oracle.OracleResult(
                        com.raheel.agenticqa.oracle.OracleOutcome.PASS, "postcondition observed"); },
                () -> reset.set(true), () -> {}));

        assertThat(result.status()).isEqualTo(com.raheel.agenticqa.core.model.ExecutionStatus.ABSTAINED);
        assertThat(result.oracleVerified()).isTrue();
        assertThat(diagnosed.get()).isTrue();
        assertThat(oracled.get()).isTrue();
        assertThat(reset.get()).isTrue();
    }
    @Test
    void alwaysRunsResetCallbacksWhenDiagnosisAbstains() {
        var reset = new AtomicBoolean();
        var verify = new AtomicBoolean();
        var result = new PilotCasePipeline().execute(new PilotCasePipeline.PhaseCallbacks(
                () -> {}, () -> {}, () -> DiagnosisOutcome.abstained("missing-evidence"),
                ignored -> new SafetyDecision(false, "unused", "unused"),
                ignored -> new BoundedRecoveryExecutor.RecoveryResult(false, "unused", "unused"),
                () -> new com.raheel.agenticqa.oracle.OracleResult(
                        com.raheel.agenticqa.oracle.OracleOutcome.UNKNOWN, "not reached"),
                () -> reset.set(true), () -> verify.set(true)));

        assertThat(result.status()).isEqualTo(com.raheel.agenticqa.core.model.ExecutionStatus.ABSTAINED);
        assertThat(result.resetRequired()).isTrue();
        assertThat(reset.get()).isTrue();
        assertThat(verify.get()).isTrue();
    }

    @Test
    void recordsIncompleteWhenResetVerificationFails() {
        var result = new PilotCasePipeline().execute(new PilotCasePipeline.PhaseCallbacks(
                () -> {}, () -> {}, () -> DiagnosisOutcome.abstained("missing-evidence"),
                ignored -> new SafetyDecision(false, "unused", "unused"),
                ignored -> new BoundedRecoveryExecutor.RecoveryResult(false, "unused", "unused"),
                () -> new com.raheel.agenticqa.oracle.OracleResult(
                        com.raheel.agenticqa.oracle.OracleOutcome.UNKNOWN, "not reached"),
                () -> {}, () -> { throw new IllegalStateException("baseline not restored"); }));

        assertThat(result.status()).isEqualTo(com.raheel.agenticqa.core.model.ExecutionStatus.INCOMPLETE);
        assertThat(result.explanation()).contains("reset-verification-failed");
    }
}
