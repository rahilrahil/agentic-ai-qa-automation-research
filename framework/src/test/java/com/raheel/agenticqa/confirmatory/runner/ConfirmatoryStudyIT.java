package com.raheel.agenticqa.confirmatory.runner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.config.AiConfigurationLoader;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.confirmatory.ConfirmatoryAiClient;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.FaultController;
import com.raheel.agenticqa.confirmatory.HaltRule;
import com.raheel.agenticqa.confirmatory.ScenarioCatalog;
import com.raheel.agenticqa.confirmatory.StudyFaultController;
import com.raheel.agenticqa.confirmatory.StudyManifest;
import com.raheel.agenticqa.confirmatory.StudyOrchestrator;
import com.raheel.agenticqa.confirmatory.StudyRunner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.TreeMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Entry point for the confirmatory study; not a BDD scenario because the study is one orchestrated
 * execution of many scenario groups rather than an independent test case. Controlled by system
 * properties (run through the {@code confirmatory-study} Maven profile):
 *
 * <ul>
 *   <li>{@code study.command} = PREFLIGHT | AUDIT | LOCK | RUN | FIDELITY | ANALYZE</li>
 *   <li>{@code study.manifest} = path of the locked manifest; RUN verifies the live state against it first
 *       and refuses to start on any mismatch (mandatory for the CONFIRMATORY phase)</li>
 *   <li>{@code study.scenarios} = comma-separated ids (default: all of {@code study.split})</li>
 *   <li>{@code study.split} = DEVELOPMENT | CONFIRMATORY</li>
 *   <li>{@code study.output}, {@code study.repeats}, {@code study.seed}, {@code study.domMaxChars},
 *       {@code study.maxInputTokens}</li>
 * </ul>
 * AUDIT needs no API key and spends nothing: it runs every candidate action of each scenario once and
 * records the original assertion and independent oracle after each.
 */
public final class ConfirmatoryStudyIT {
    private static String property(String key, String fallback) {
        return System.getProperty(key, fallback);
    }

    private static List<ConfirmatoryScenario> selected() {
        String ids = property("study.scenarios", "");
        if (!ids.isBlank()) return Arrays.stream(ids.split(",")).map(String::trim).map(ScenarioCatalog::byId).toList();
        return ScenarioCatalog.ofSplit(ConfirmatoryScenario.Split.valueOf(property("study.split", "CONFIRMATORY")));
    }

    @Test
    void execute() throws Exception {
        String command = property("study.command", "");
        if (command.isBlank()) return;
        Path framework = Path.of("").toAbsolutePath();
        FrameworkConfig config = new ConfigLoader().load();
        FaultController faults = new StudyFaultController(framework);
        Path output = framework.resolve(property("study.output", "artifacts/results/confirmatory-scratch"));
        int domMaxChars = Integer.parseInt(property("study.domMaxChars", "60000"));

        switch (command) {
            case "PREFLIGHT" -> {
                AiConfiguration ai = new AiConfigurationLoader().load(Path.of("config", "ai.properties"));
                new ConfirmatoryAiClient(ai).preflight();
                System.out.println("STUDY_PREFLIGHT=OK model=" + ai.model());
            }
            case "AUDIT" -> {
                StudyRunner runner = new StudyRunner(config, faults, null, "AUDIT", domMaxChars, output);
                Map<String, Map<String, String>> report = new LinkedHashMap<>();
                for (ConfirmatoryScenario scenario : selected()) {
                    FaultController.Endpoint baseline = faults.baseline(scenario.application());
                    FaultController.Endpoint endpoint = faults.activate(scenario.faultId());
                    try {
                        report.put(scenario.id(), runner.auditActions(scenario, endpoint));
                    } finally {
                        faults.baseline(scenario.application());
                    }
                    System.out.println("STUDY_AUDIT " + scenario.id() + " " + report.get(scenario.id()));
                }
                Files.createDirectories(output);
                new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(output.resolve("audit.json").toFile(), report);
            }
            case "FIDELITY" -> {
                StudyRunner runner = new StudyRunner(config, faults, null, "FIDELITY", domMaxChars, output);
                int threshold = Integer.parseInt(property("study.frozenThreshold", "70"));
                List<StudyRunner.Fidelity> results = new java.util.ArrayList<>();
                for (ConfirmatoryScenario scenario : selected()) {
                    Path runFile = output.resolve(scenario.id()).resolve("repeat-01").resolve("run.json");
                    var stored = com.raheel.agenticqa.confirmatory.RunMeasurement.read(runFile);
                    if (stored.errorCause != null || stored.diagnosis == null) continue;
                    faults.baseline(scenario.application());
                    FaultController.Endpoint endpoint = faults.activate(scenario.faultId());
                    try {
                        results.add(runner.checkFidelity(scenario, stored,
                                com.raheel.agenticqa.experiments.ComparisonCondition.P, threshold, endpoint));
                        results.add(runner.checkFidelity(scenario, stored,
                                com.raheel.agenticqa.experiments.ComparisonCondition.B2, 0, faults.resetState(scenario.faultId())));
                    } finally {
                        faults.baseline(scenario.application());
                    }
                }
                new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(output.resolve("fidelity.json").toFile(), results);
                long mismatches = results.stream().filter(r -> !r.match()).count();
                System.out.println("STUDY_FIDELITY checked=" + results.size() + " mismatches=" + mismatches);
            }
            case "ANALYZE" -> {
                var runs = com.raheel.agenticqa.confirmatory.AnalysisReport.load(output);
                var summary = com.raheel.agenticqa.confirmatory.AnalysisReport.generate(runs,
                        Integer.parseInt(property("study.frozenThreshold", "70")), output.resolve("analysis"));
                System.out.println("STUDY_ANALYZED runs=" + summary.path("runs").asInt());
            }
            case "LOCK" -> {
                AiConfiguration ai = new AiConfigurationLoader().load(Path.of("config", "ai.properties"));
                Map<String, String> parameters = new TreeMap<>();
                for (String key : List.of("study.repeats", "study.seed", "study.domMaxChars", "study.maxInputTokens", "study.split")) {
                    parameters.put(key, property(key, ""));
                }
                parameters.put("thresholds", "60,70,80,90");
                var manifest = StudyManifest.generate(framework, framework.getParent().resolve("applications"), ai, parameters, true);
                StudyManifest.write(manifest, framework.resolve(property("study.manifest", "artifacts/confirmatory/study-manifest.json")));
                System.out.println("STUDY_LOCKED commit=" + manifest.path("git").path("commit").asText());
            }
            case "RUN" -> {
                AiConfiguration ai = new AiConfigurationLoader().load(Path.of("config", "ai.properties"));
                String manifestPath = property("study.manifest", "");
                if (property("study.phase", "CONFIRMATORY").equals("CONFIRMATORY") && manifestPath.isBlank()) {
                    throw new IllegalStateException("The CONFIRMATORY phase requires -Dstudy.manifest=<locked manifest>");
                }
                if (!manifestPath.isBlank()) {
                    var locked = new ObjectMapper().readTree(framework.resolve(manifestPath).toFile());
                    List<String> mismatches = StudyManifest.verify(locked, framework, framework.getParent().resolve("applications"), ai);
                    if (!mismatches.isEmpty()) {
                        throw new IllegalStateException("Study lock violated:\n" + String.join("\n", mismatches));
                    }
                }
                ConfirmatoryAiClient client = new ConfirmatoryAiClient(ai);
                client.preflight();
                StudyRunner runner = new StudyRunner(config, faults, client::diagnose, property("study.phase", "CONFIRMATORY"),
                        domMaxChars, output);
                StudyOrchestrator orchestrator = new StudyOrchestrator(config, faults, runner, output,
                        Integer.parseInt(property("study.repeats", "1")), Long.parseLong(property("study.seed", "20261212")),
                        new HaltRule(Long.parseLong(property("study.maxInputTokens", "20000000"))));
                var runs = orchestrator.run(selected());
                assertTrue(runs.stream().noneMatch(r -> r.errorFatal), "A fatal provider failure occurred");
            }
            default -> throw new IllegalArgumentException("Unknown study.command: " + command);
        }
    }
}
