package com.raheel.agenticqa.oracle;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Builds an auditable oracle-outcome report from executed pilot records.
 * Only recognized pilot record schemas are included;
 * planning files and other JSON artefacts cannot silently change denominators.
 */
public final class OracleMeasurementReport {
    private static final Set<String> PILOT_SCHEMAS = Set.of("pilot-execution-v1", "pilot-execution-v3");
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public Report summarize(Path recordsRoot) {
        Objects.requireNonNull(recordsRoot, "recordsRoot is required");
        if (!Files.isDirectory(recordsRoot)) {
            throw new IllegalArgumentException("Pilot records directory does not exist: " + recordsRoot);
        }
        List<Run> runs = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(recordsRoot)) {
            paths.filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .forEach(path -> readPilotRecord(path).ifPresent(run -> runs.add(run)));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to scan pilot records: " + recordsRoot, exception);
        }
        Map<String, ScenarioSummary> scenarios = new LinkedHashMap<>();
        runs.stream().map(Run::scenarioId).distinct().sorted().forEach(id ->
                scenarios.put(id, summarizeScenario(id, runs.stream().filter(run -> id.equals(run.scenarioId)).toList())));
        return new Report(runs.size(),
                runs.stream().filter(run -> run.oracleExecuted).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.PASS).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.FAIL).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.UNKNOWN).count(),
                runs.stream().filter(run -> run.outcome == null).count(),
                scenarios);
    }

    public void write(Path recordsRoot, Path reportFile) {
        Objects.requireNonNull(reportFile, "reportFile is required");
        try {
            Path parent = reportFile.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            mapper.writerWithDefaultPrettyPrinter().writeValue(reportFile.toFile(), summarize(recordsRoot));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write oracle measurement report: " + reportFile, exception);
        }
    }

    private java.util.Optional<Run> readPilotRecord(Path path) {
        try {
            JsonNode root = mapper.readTree(path.toFile());
            if (!PILOT_SCHEMAS.contains(root.path("schemaVersion").asText())) return java.util.Optional.empty();
            String scenario = root.path("scenarioId").asText("").trim();
            if (scenario.isEmpty()) throw new IllegalStateException("Pilot record has no scenarioId: " + path);
            JsonNode oracle = root.path("oracle");
            boolean executed = oracle.path("executed").asBoolean(false);
            String outcomeText = oracle.path("outcome").asText("").trim();
            OracleOutcome outcome = switch (outcomeText) {
                case "PASS" -> OracleOutcome.PASS;
                case "FAIL" -> OracleOutcome.FAIL;
                case "UNKNOWN" -> OracleOutcome.UNKNOWN;
                default -> null;
            };
            return java.util.Optional.of(new Run(scenario, executed, outcome));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read pilot record: " + path, exception);
        }
    }

    private ScenarioSummary summarizeScenario(String scenario, List<Run> runs) {
        return new ScenarioSummary(scenario, runs.size(),
                runs.stream().filter(run -> run.oracleExecuted).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.PASS).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.FAIL).count(),
                runs.stream().filter(run -> run.outcome == OracleOutcome.UNKNOWN).count(),
                runs.stream().filter(run -> run.outcome == null).count());
    }

    private record Run(String scenarioId, boolean oracleExecuted, OracleOutcome outcome) { }

    public record ScenarioSummary(String scenarioId, long denominator, long oracleExecuted,
                                  long pass, long fail, long unknown, long notExecuted) { }

    public record Report(long denominator, long oracleExecuted, long pass, long fail,
                         long unknown, long notExecuted,
                         Map<String, ScenarioSummary> scenarios) {
        public Report {
            scenarios = Map.copyOf(scenarios);
        }

        public boolean hasCompleteOracleCoverage() {
            return denominator > 0 && oracleExecuted == denominator && notExecuted == 0;
        }
    }
}
