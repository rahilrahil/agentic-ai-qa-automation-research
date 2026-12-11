package com.raheel.agenticqa.evidence;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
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
        String screenshotPath = null;
        String environment = null;
        List<String> observations = new ArrayList<>();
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
                        failureDom = readEvidenceText(runDirectory, path, failureDom);
                    } else if (path != null) {
                        dom = readEvidenceText(runDirectory, path, dom);
                    }
                } else if ("SCREENSHOT_SNAPSHOT".equals(type)) {
                    screenshotPath = event.path("path").asText(screenshotPath);
                } else if ("BROWSER_STATUS".equals(type) || "SERVICE_HEALTH".equals(type)) {
                    environment = event.toString();
                } else if ("PAGE_READINESS".equals(type)) {
                    observations.add("PAGE_READINESS " + event.path("message").asText("")
                            + "; elapsedMillis=" + event.path("elapsedMillis").asText("[UNAVAILABLE]")
                            + "; ready=" + event.path("ready").asText("[UNAVAILABLE]"));
                } else if ("PREVIOUS_RUN_HISTORY".equals(type) && event.has("runIds")) {
                    for (String id : event.path("runIds").asText("").split(",")) {
                        if (!id.isBlank()) history.add(EvidenceSanitizer.sanitize(id));
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read persisted scenario evidence", exception);
        }
        String selectedDom = failureDom == null ? dom : failureDom;
        String screenshotPayload = screenshotDataUrl(runDirectory, screenshotPath);
        return new EvidencePackage(EvidenceSanitizer.sanitize(failedStep),
                EvidenceSanitizer.sanitize(error), EvidenceSanitizer.sanitize(stack), intendedAction,
                java.util.Optional.ofNullable(EvidenceSanitizer.sanitize(selectedDom)),
                java.util.Optional.ofNullable(screenshotPath),
                java.util.Optional.ofNullable(screenshotPayload),
                java.util.Optional.ofNullable(sha256(screenshotPayload)),
                java.util.Optional.ofNullable(EvidenceSanitizer.sanitize(environment)),
                observations.stream().map(EvidenceSanitizer::sanitize).toList(), List.copyOf(history));
    }

    private String readEvidenceText(Path runDirectory, String rawPath, String fallback) {
        Path path = resolveEvidencePath(runDirectory, rawPath);
        if (path == null || !Files.isRegularFile(path)) return fallback;
        try { return Files.readString(path); }
        catch (IOException exception) { return fallback; }
    }

    private String screenshotDataUrl(Path runDirectory, String rawPath) {
        Path path = resolveEvidencePath(runDirectory, rawPath);
        if (path == null || !Files.isRegularFile(path)) return null;
        try {
            String name = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            String mime = name.endsWith(".jpg") || name.endsWith(".jpeg") ? "image/jpeg" : "image/png";
            return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(path));
        } catch (IOException exception) {
            return null;
        }
    }

    private String sha256(String dataUrl) {
        if (dataUrl == null) return null;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(dataUrl.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private Path resolveEvidencePath(Path runDirectory, String rawPath) {
        if (rawPath == null || rawPath.isBlank()) return null;
        try {
            Path root = runDirectory.toAbsolutePath().normalize();
            Path raw = Path.of(rawPath);
            if (raw.isAbsolute()) {
                Path resolved = raw.normalize();
                return resolved.startsWith(root) ? resolved : null;
            }
            Path resolved = root.resolve(raw).normalize();
            if (resolved.startsWith(root) && Files.isRegularFile(resolved)) return resolved;
            Path leaf = raw.getFileName() == null ? null : root.resolve(raw.getFileName()).normalize();
            return leaf != null && leaf.startsWith(root) ? leaf : null;
        } catch (RuntimeException invalidPath) {
            return null;
        }
    }

}
