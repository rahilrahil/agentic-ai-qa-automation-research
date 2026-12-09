package com.raheel.agenticqa.evidence;

import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EvidencePackageFactoryTest {
    @Test
    void buildsOnlyFromPersistedPermittedEvents() throws Exception {
        var root = Files.createTempDirectory("evidence-package");
        var recorder = new ScenarioEvidenceRecorder(root, "scenario");
        recorder.record("STEP_EXCEPTION", "NoSuchElementException", Map.of(
                "step", "Search for Apple", "stackTrace", "trace"));
        recorder.record("SERVICE_HEALTH", "health", Map.of("httpStatus", "200"));
        recorder.finish("FAILED", null, null);

        var result = new EvidencePackageFactory().fromRun(recorder.resultFile().getParent(),
                new IntendedAction("Product search", "search control", "Search for Apple"));

        assertThat(result.failedStep()).isEqualTo("Search for Apple");
        assertThat(result.errorMessage()).contains("NoSuchElementException");
        assertThat(result.stackTrace()).isEqualTo("trace");
        assertThat(result.environmentStatus()).isPresent();
    }

    @Test
    void promotesControlledFlowFailureAndFailureDomToAgentEvidence() throws Exception {
        var root = Files.createTempDirectory("controlled-flow-evidence");
        var recorder = new ScenarioEvidenceRecorder(root, "scenario");
        recorder.record("DOM_SNAPSHOT", "Failure-time DOM captured", Map.of(
                "path", "artifacts/results/PetClinic_owner-search_locator_drift_candidate/dom.html",
                "phase", "CONTROLLED_FLOW_FAILURE"));
        recorder.record("CONTROLLED_FLOW_FAILURE", "Authenticated application flow failed", Map.of(
                "cucumberStep", "the authenticated Apple-search flow is executed",
                "exception", "TimeoutException", "phase", "CONTROLLED_FLOW_FAILURE"));
        recorder.finish("PASSED", null, null);

        var result = new EvidencePackageFactory().fromRun(recorder.resultFile().getParent(),
                new IntendedAction("Product search", "search control", "Search for Apple"));

        assertThat(result.failedStep()).isEqualTo("the authenticated Apple-search flow is executed");
        assertThat(result.errorMessage()).contains("Authenticated application flow failed");
        assertThat(result.stackTrace()).isEqualTo("TimeoutException");
        String agentVisibleDomReference = result.domOrAccessibility().orElseThrow();
        assertThat(agentVisibleDomReference).isEqualTo("dom.html");
        assertThat(agentVisibleDomReference).doesNotContain("locator_drift");
    }
}
