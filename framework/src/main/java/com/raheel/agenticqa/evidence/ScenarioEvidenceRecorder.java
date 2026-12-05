package com.raheel.agenticqa.evidence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Writes ordered, redacted scenario evidence and a final summary for the diagnosis agent. */
public final class ScenarioEvidenceRecorder implements AutoCloseable {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final Path directory;
    private final Path eventsFile;
    private final Path resultFile;
    private final BufferedWriter events;
    private final long startedNanos = System.nanoTime();
    private int sequence;
    private boolean closed;

    public ScenarioEvidenceRecorder(Path root, String scenarioName) {
        Objects.requireNonNull(root, "root is required");
        String runId = Instant.now().toString().replace(":", "-") + "-" + UUID.randomUUID().toString().substring(0, 8);
        this.directory = root.resolve(safe(scenarioName)).resolve(runId);
        this.eventsFile = directory.resolve("events.jsonl");
        this.resultFile = directory.resolve("scenario-result.json");
        try {
            Files.createDirectories(directory);
            this.events = Files.newBufferedWriter(eventsFile, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to create scenario evidence directory", exception);
        }
    }

    public synchronized void record(String type, String message) {
        record(type, message, Map.of());
    }

    public synchronized void record(String type, String message, Map<String, ?> details) {
        if (closed) {
            return;
        }
        ObjectNode node = MAPPER.createObjectNode();
        node.put("sequence", ++sequence);
        node.put("timestamp", Instant.now().toString());
        node.put("type", EvidenceSanitizer.sanitize(type));
        node.put("message", EvidenceSanitizer.sanitize(message));
        if (details != null) {
            details.forEach((key, value) -> node.put(key, EvidenceSanitizer.sanitize(String.valueOf(value))));
        }
        try {
            events.write(MAPPER.writeValueAsString(node));
            events.newLine();
            events.flush();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write scenario evidence", exception);
        }
    }

    public synchronized void finish(String status, String screenshotPath, Throwable failure) {
        if (closed) {
            return;
        }
        record("SCENARIO_FINISHED", status, Map.of(
                "durationMs", String.valueOf((System.nanoTime() - startedNanos) / 1_000_000),
                "screenshotPath", screenshotPath == null ? "" : screenshotPath,
                "error", failure == null ? "" : failure.toString()));
        ObjectNode result = MAPPER.createObjectNode();
        result.put("status", EvidenceSanitizer.sanitize(status));
        result.put("eventsFile", eventsFile.toString());
        result.put("screenshotPath", EvidenceSanitizer.sanitize(screenshotPath));
        result.put("durationMs", (System.nanoTime() - startedNanos) / 1_000_000);
        result.put("failure", EvidenceSanitizer.sanitize(failure == null ? null : failure.toString()));
        try {
            Files.writeString(resultFile, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(result), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write scenario result", exception);
        } finally {
            close();
        }
    }

    public Path eventsFile() { return eventsFile; }
    public Path resultFile() { return resultFile; }
    /** Directory containing the current repeat's agent-visible evidence files. */
    public Path directory() { return directory; }

    public void recordPreviousRuns(Path root, String scenarioName) {
        Path scenarioDirectory = root.resolve(safe(scenarioName));
        if (!Files.isDirectory(scenarioDirectory)) {
            record("PREVIOUS_RUN_HISTORY", "No previous runs found");
            return;
        }
        try {
            String history;
            try (var runs = Files.list(scenarioDirectory)) {
                history = runs.filter(Files::isDirectory)
                        .map(path -> path.getFileName().toString())
                        .sorted()
                        .reduce((first, second) -> first + "," + second)
                        .orElse("");
            }
            record("PREVIOUS_RUN_HISTORY", history.isBlank() ? "No previous runs found" : "Previous runs found",
                    Map.of("runIds", history));
        } catch (IOException exception) {
            record("PREVIOUS_RUN_HISTORY", "History unavailable", Map.of("reason", exception.toString()));
        }
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            try { events.close(); } catch (IOException exception) {
                throw new IllegalStateException("Unable to close scenario evidence", exception);
            }
        }
    }

    private static String safe(String value) {
        return value == null ? "unknown-scenario" : value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
