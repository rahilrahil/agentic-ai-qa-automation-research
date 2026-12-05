package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfigurationLoader;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Manual live-API verification; opt in with -Dlive.ai=true to avoid accidental spend. */
class LiveDiagnosisExecutionIT {
    @Test
    void diagnosesPersistedFailureEvidenceThroughConfiguredAgent() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("live.ai"), "Live AI test is opt-in");
        Path results = Path.of("artifacts/results");
        Path run = Files.walk(results)
                .filter(path -> path.getFileName().toString().equals("scenario-result.json"))
                .filter(path -> path.toString().contains("Product_detail__basket__registration_and_order_completion"))
                .filter(path -> {
                    try { return Files.readString(path).contains("\"status\" : \"FAILED\""); }
                    catch (Exception ignored) { return false; }
                })
                .map(Path::getParent)
                .max(Comparator.comparing(Path::toString))
                .orElseThrow(() -> new IllegalStateException("No persisted failed run was found"));
        var configuration = new AiConfigurationLoader().load(Path.of("config/ai.properties"));
        DiagnosisOutcome outcome = new DiagnosisExecutionService(configuration).diagnose(run,
                new IntendedAction("Product search", "Apple", "Search for Apple and observe products"));
        assertNotNull(outcome);
        System.out.println("LIVE_DIAGNOSIS_ABSTAINED=" + outcome.abstained());
        System.out.println("LIVE_DIAGNOSIS_REASON=" + (outcome.abstained() ? outcome.abstentionReason() : "diagnosed"));
        outcome.diagnosis().ifPresent(value -> System.out.println("LIVE_DIAGNOSIS_RESULT="
                + value.primaryCause() + ", confidence=" + value.confidencePercent()));
    }
}
