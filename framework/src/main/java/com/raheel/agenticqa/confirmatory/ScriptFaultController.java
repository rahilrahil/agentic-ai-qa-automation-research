package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Drives {@code scripts/confirmatory/fault-control.ps1}. The script prints one JSON line
 * {@code {"browserBaseUrl":...,"directBaseUrl":...}} as its last output line; any non-zero exit code or
 * timeout is a harness failure and is thrown so the run becomes EXECUTION_ERROR, never a measurement.
 */
public final class ScriptFaultController implements FaultController {
    private static final long TIMEOUT_MINUTES = 15;
    private final Path frameworkRoot;
    private final ObjectMapper mapper = new ObjectMapper();

    public ScriptFaultController(Path frameworkRoot) {
        this.frameworkRoot = frameworkRoot;
    }

    @Override
    public Endpoint activate(String faultId) {
        return run(List.of("-Command", "Activate", "-FaultId", faultId));
    }

    @Override
    public Endpoint resetState(String faultId) {
        return run(List.of("-Command", "ResetState", "-FaultId", faultId));
    }

    @Override
    public Endpoint baseline(ApplicationUnderTest application) {
        String app = switch (application) {
            case JUICE_SHOP -> "juice";
            case SPRING_PET_CLINIC -> "petclinic";
            default -> throw new IllegalArgumentException("No confirmatory fault control for " + application);
        };
        return run(List.of("-Command", "Baseline", "-App", app));
    }

    private Endpoint run(List<String> arguments) {
        java.util.ArrayList<String> command = new java.util.ArrayList<>(List.of("powershell.exe", "-NoProfile",
                "-ExecutionPolicy", "Bypass", "-File",
                frameworkRoot.resolve("scripts/confirmatory/fault-control.ps1").toString()));
        command.addAll(arguments);
        try {
            // Output goes to a file, not a pipe: an application the script starts inherits its stdout, and a
            // pipe would stay open until that application exits, hanging the harness.
            java.nio.file.Path log = java.nio.file.Files.createTempFile("fault-control-", ".log");
            Process process = new ProcessBuilder(command).directory(frameworkRoot.toFile())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("fault-control timed out: " + arguments);
            }
            String output = java.nio.file.Files.readString(log, StandardCharsets.UTF_8);
            java.nio.file.Files.deleteIfExists(log);
            if (process.exitValue() != 0) {
                throw new IllegalStateException("fault-control failed (" + process.exitValue() + "): " + arguments
                        + " :: " + tail(output));
            }
            String last = output.lines().filter(line -> line.trim().startsWith("{")).reduce((a, b) -> b)
                    .orElseThrow(() -> new IllegalStateException("fault-control printed no JSON: " + tail(output)));
            JsonNode node = mapper.readTree(last);
            return new Endpoint(node.path("browserBaseUrl").asText(), node.path("directBaseUrl").asText());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to run fault-control", exception);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("fault-control interrupted", interrupted);
        }
    }

    private static String tail(String output) {
        return output.length() <= 600 ? output : output.substring(output.length() - 600);
    }
}
