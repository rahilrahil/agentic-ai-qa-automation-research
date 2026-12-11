package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.evidence.EvidencePackageFactory;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Connects persisted scenario evidence to the bounded live diagnosis agent. */
public final class DiagnosisExecutionService {
    private final EvidencePackageFactory evidenceFactory;
    private final FailureDiagnosisAgent agent;
    private final ObjectMapper mapper = new ObjectMapper();

    public DiagnosisExecutionService(AiConfiguration configuration) {
        this(new EvidencePackageFactory(), new BoundedFailureDiagnosisAgent(configuration));
    }

    DiagnosisExecutionService(EvidencePackageFactory evidenceFactory, FailureDiagnosisAgent agent) {
        this.evidenceFactory = Objects.requireNonNull(evidenceFactory, "evidenceFactory is required");
        this.agent = Objects.requireNonNull(agent, "agent is required");
    }

    /** Reads only persisted, agent-visible evidence; hidden fault/oracle metadata is never added. */
    public DiagnosisOutcome diagnose(Path runDirectory, IntendedAction intendedAction) {
        var evidence = evidenceFactory.fromRun(runDirectory, intendedAction);
        persistDiagnosisInput(runDirectory, evidence);
        return agent.diagnose(evidence);
    }

    /** Persists the exact sanitized evidence view supplied to the agent. */
    private void persistDiagnosisInput(Path runDirectory, com.raheel.agenticqa.evidence.EvidencePackage evidence) {
        ObjectNode view = mapper.createObjectNode();
        view.put("viewType", "DIAGNOSIS_INPUT");
        ObjectNode input = view.putObject("evidence");
        input.put("failedStep", evidence.failedStep());
        input.put("errorMessage", evidence.errorMessage());
        input.put("stackTrace", evidence.stackTrace());
        input.set("intendedAction", mapper.valueToTree(evidence.intendedAction()));
        input.put("domOrAccessibility", evidence.domOrAccessibility().orElse("[UNAVAILABLE]"));
        input.put("screenshotAvailable", evidence.screenshotDataUrl().isPresent());
        input.put("screenshotSha256", evidence.screenshotSha256().orElse("[UNAVAILABLE]"));
        input.put("screenshotSentToModel", evidence.screenshotDataUrl().isPresent());
        input.put("environmentStatus", evidence.environmentStatus().orElse("[UNAVAILABLE]"));
        input.set("permittedRunObservations", mapper.valueToTree(evidence.permittedRunObservations()));
        input.set("recentRunHistory", mapper.valueToTree(evidence.recentRunHistory()));
        try {
            Files.writeString(runDirectory.resolve("diagnosis-input.json"),
                    mapper.writerWithDefaultPrettyPrinter().writeValueAsString(view));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist diagnosis input evidence", exception);
        }
    }
}
