package com.raheel.agenticqa.bdd.runner;

import io.cucumber.core.cli.Main;
import com.raheel.agenticqa.bdd.hooks.PilotExecutionGate;
import com.raheel.agenticqa.experiments.CandidateThresholdMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Runs the ten frozen pilot-candidate feature scenarios; repeats are coordinated separately. */
public final class PilotCandidatesIT {
    @Test
    void frozenPilotCandidatesAreExecutable() {
        PilotExecutionGate.reset();
        // Candidate mode is explicitly development/pilot-only and validates its
        // threshold before any browser scenario is started.
        CandidateThresholdMode.fromSystemProperties();
        String tagFilter = System.getProperty("pilot.tags", "@pilot-candidate");
        String cucumberReport = System.getProperty("pilot.cucumberReport",
                "artifacts/results/cucumber-pilot-candidates.json");
        byte exit = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--glue", "com.raheel.agenticqa.bdd.hooks",
                "--plugin", "pretty", "--plugin", "summary",
                "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                "--plugin", "json:" + cucumberReport,
                "--tags", tagFilter,
                "classpath:features/pilot-candidates"
        }, Thread.currentThread().getContextClassLoader());
        assertEquals(0, exit, "Frozen pilot candidate scenario failed");
    }
}
