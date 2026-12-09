package com.raheel.agenticqa.bdd.hooks;

import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.context.ScenarioContext;
import com.raheel.agenticqa.evidence.EvidenceContext;
import com.raheel.agenticqa.evidence.BrowserEvidenceCapture;
import com.raheel.agenticqa.evidence.ScenarioEvidenceRecorder;
import com.raheel.agenticqa.evidence.ServiceHealthEvidence;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import io.cucumber.java.AfterStep;
import io.cucumber.java.BeforeStep;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

import java.nio.file.Path;

/** Owns UI scenario setup and cleanup; feature steps remain focused on user-visible behavior. */
public final class BrowserHooks {
    private final DriverManager drivers;
    private final ScenarioContext context;
    private FrameworkConfig config;
    private ScenarioEvidenceRecorder evidence;
    private final BrowserEvidenceCapture browserEvidence = new BrowserEvidenceCapture();
    private final ServiceHealthEvidence healthEvidence = new ServiceHealthEvidence();

    public BrowserHooks(DriverManager drivers, ScenarioContext context) {
        this.drivers = drivers;
        this.context = context;
    }

    @Before("@ui or @pilot-candidate")
    public void startBrowser(Scenario scenario) {
        if (scenario.getSourceTagNames().contains("@pilot-candidate")) {
            PilotExecutionGate.assertOpen();
        }
        config = new ConfigLoader().load();
        evidence = new ScenarioEvidenceRecorder(Path.of(config.runtime().resultDirectory()), scenario.getName());
        EvidenceContext.open(evidence);
        evidence.record("SCENARIO_STARTED", scenario.getName());
        evidence.recordPreviousRuns(Path.of(config.runtime().resultDirectory()), scenario.getName());
        if (scenario.getSourceTagNames().contains("@juiceshop")) {
            healthEvidence.record(evidence, config.application(ApplicationUnderTest.JUICE_SHOP),
                    config.runtime().readinessTimeoutSeconds());
        } else if (scenario.getSourceTagNames().contains("@orangehrm")) {
            healthEvidence.record(evidence, config.application(ApplicationUnderTest.ORANGE_HRM),
                    config.runtime().readinessTimeoutSeconds());
        }
        drivers.start(config.runtime());
    }

    @AfterStep("@ui or @pilot-candidate")
    public void recordStep(Scenario scenario) {
        if (evidence != null) {
            evidence.record(scenario.isFailed() ? "STEP_FAILED" : "STEP_COMPLETED",
                    "Cucumber step boundary");
        }
    }

    @BeforeStep("@ui or @pilot-candidate")
    public void startStep() {
        if (evidence != null) evidence.record("STEP_STARTED", "Cucumber step boundary");
    }

    // Pilot cleanup runs before this hook (higher @After order), while the
    // browser is still available for reset verification.
    @After(value = "@ui or @pilot-candidate", order = 0)
    public void stopBrowser(Scenario scenario) {
        String screenshotPath = null;
        try {
            if (evidence != null) {
                try {
                    var consolePath = browserEvidence.captureConsole(drivers.current(), evidence.resultFile().getParent());
                    evidence.record("BROWSER_STATUS", "Browser state captured", java.util.Map.of(
                            "url", browserEvidence.currentUrl(drivers.current()),
                            "title", browserEvidence.title(drivers.current()),
                            "consolePath", consolePath == null ? "[UNAVAILABLE]" : consolePath.toString()));
                } catch (IllegalStateException ignored) {
                    evidence.record("BROWSER_STATUS", "Browser state unavailable");
                }
            }
            if (scenario.isFailed() && config != null) {
                try {
                    screenshotPath = drivers.captureScreenshot(Path.of(config.runtime().screenshotDirectory()), scenario.getName()).toString();
                } catch (IllegalStateException ignored) {
                    // Browser startup failures must not hide the original test failure.
                }
            }
            // DOM is a permitted diagnosis source for both successful and failed
            // scenarios. Capturing it at teardown preserves the actual final page
            // state; it is never reconstructed later from hidden fault metadata.
            if (evidence != null) {
                try {
                    var domPath = browserEvidence.captureDom(drivers.current(), evidence.resultFile().getParent(), "dom-final.html");
                    evidence.record("DOM_SNAPSHOT", scenario.isFailed() ? "Failure-time DOM captured" : "Final DOM captured", java.util.Map.of(
                            "path", domPath.toString(),
                            "url", browserEvidence.currentUrl(drivers.current()),
                            "title", browserEvidence.title(drivers.current())));
                } catch (IllegalStateException ignored) {
                    // Browser startup/teardown failures may leave no DOM to capture.
                }
            }
        } finally {
            try {
                if (evidence != null) evidence.finish(scenario.isFailed() ? "FAILED" : "PASSED", screenshotPath, null);
            } finally {
                drivers.quit();
                context.clear();
                EvidenceContext.clear();
                evidence = null;
            }
        }
    }
}

