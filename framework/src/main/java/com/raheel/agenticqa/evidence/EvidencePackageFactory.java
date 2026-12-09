package com.raheel.agenticqa.evidence;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Builds the agent-visible package from persisted run evidence without adding hidden metadata. */
public final class EvidencePackageFactory {
    private final ObjectMapper mapper = new ObjectMapper();

    public EvidencePackage fromRun(Path runDirectory, IntendedAction intendedAction) {
        if (runDirectory == null || !Files.isDirectory(runDirectory)) {
            throw new IllegalArgumentException("runDirectory must exist");
        }
        if (intendedAction == null) {
            throw new IllegalArgumentException("intendedAction is required; it cannot be invented");
        }
        String failedStep = "[UNAVAILABLE]";
        String error = "[UNAVAILABLE]";
        String stack = "[UNAVAILABLE]";
        String dom = null;
        String failureDom = null;
        String screenshot = evidenceFileName(readResult(runDirectory, "screenshotPath"));
        String environment = null;
        List<String> history = new ArrayList<>();
        Path events = runDirectory.resolve("events.jsonl");
        try {
            for (String line : Files.readAllLines(events)) {
                JsonNode event = mapper.readTree(line);
                String type = event.path("type").asText();
                if ("STEP_EXCEPTION".equals(type)) {
                    failedStep = event.path("step").asText(failedStep);
                    error = event.path("message").asText(error);
                    stack = event.path("stackTrace").asText(stack);
                } else if ("CONTROLLED_FLOW_FAILURE".equals(type)
                        && "[UNAVAILABLE]".equals(error)) {
                    // Controlled pilot failures are deliberately caught by the
                    // step so Cucumber can continue to diagnosis, recovery and
                    // oracle. Promote that observed failure into the same
                    // agent-visible contract as a step exception without adding
                    // hidden fault metadata.
                    failedStep = event.path("cucumberStep").asText(failedStep);
                    error = event.path("message").asText(error);
                    stack = event.path("exception").asText(stack);
                } else if ("DOM_SNAPSHOT".equals(type)) {
                    String path = event.path("path").asText(null);
                    if ("CONTROLLED_FLOW_FAILURE".equals(event.path("phase").asText())) {
                        failureDom = path == null ? failureDom : evidenceFileName(path);
                    } else if (path != null) {
                        dom = evidenceFileName(path);
                    }
                } else if ("BROWSER_STATUS".equals(type) || "SERVICE_HEALTH".equals(type)) {
                    environment = event.toString();
                } else if ("PREVIOUS_RUN_HISTORY".equals(type) && event.has("runIds")) {
                    for (String id : event.path("runIds").asText("").split(",")) {
                        if (!id.isBlank()) history.add(EvidenceSanitizer.sanitize(id));
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read persisted scenario evidence", exception);
        }
        return new EvidencePackage(EvidenceSanitizer.sanitize(failedStep),
                EvidenceSanitizer.sanitize(error), EvidenceSanitizer.sanitize(stack), intendedAction,
                java.util.Optional.ofNullable(EvidenceSanitizer.sanitize(failureDom == null ? dom : failureDom)),
                java.util.Optional.ofNullable(EvidenceSanitizer.sanitize(screenshot)),
                java.util.Optional.ofNullable(EvidenceSanitizer.sanitize(environment)), List.copyOf(history));
    }

    private String readResult(Path directory, String field) {
        Path result = directory.resolve("scenario-result.json");
        if (!Files.isRegularFile(result)) return null;
        try { return mapper.readTree(result.toFile()).path(field).asText(null); }
        catch (IOException exception) { return null; }
    }

    /**
     * Keep scenario IDs and fault labels embedded in artifact directory names
     * out of the diagnosis payload while retaining the evidence file reference.
     */
    private String evidenceFileName(String path) {
        if (path == null || path.isBlank()) return path;
        String portable = path.replace('\\', '/');
        int separator = portable.lastIndexOf('/');
        return separator >= 0 ? portable.substring(separator + 1) : portable;
    }
}
