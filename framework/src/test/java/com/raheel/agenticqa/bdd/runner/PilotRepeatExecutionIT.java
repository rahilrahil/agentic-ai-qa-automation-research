package com.raheel.agenticqa.bdd.runner;

import com.raheel.agenticqa.bdd.hooks.PilotExecutionGate;
import com.raheel.agenticqa.core.model.ExecutionStatus;
import com.raheel.agenticqa.experiments.ScenarioRunRecord;
import com.raheel.agenticqa.experiments.ScenarioRunStore;
import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Executes the ten frozen pilot candidates five times each. Every Cucumber
 * invocation is isolated by scenario tag and every completed invocation gets
 * its own persisted repeat record. A reset failure stops the sequence.
 */
public final class PilotRepeatExecutionIT {
    private static final int REPEAT_COUNT = 5;
    private static final List<String> SCENARIO_TAGS = List.of(
            "@scenario-PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001",
            "@scenario-PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001",
            "@scenario-PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001",
            "@scenario-PILOT-ORANGEHRM-TIMING-LOGIN-001",
            "@scenario-PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001",
            "@scenario-PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001",
            "@scenario-PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001",
            "@scenario-PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001",
            "@scenario-PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001",
            "@scenario-PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001");

    @Test
    void executeFrozenPilotCandidatesFiveTimesEach() {
        ScenarioRunStore store = new ScenarioRunStore();
        Path output = Path.of(System.getProperty("pilot.outputDirectory", "artifacts/results"));
        prepareAuthoritativeOutput(output);
        Map<String, Path> approvedReviews = loadApprovedReviewMap();
        int persisted = 0;

        for (String tag : SCENARIO_TAGS) {
            String scenarioId = tag.substring(1).replaceFirst("^scenario-", "");
            for (int repeat = 1; repeat <= REPEAT_COUNT; repeat++) {
                PilotExecutionGate.reset();
                System.setProperty("pilot.repeat", String.valueOf(repeat));
                System.setProperty("pilot.fullOutputDirectory", output.resolve("full").toString());
                Path approvedReview = approvedReviews.get(scenarioId);
                if (approvedReview == null) {
                    throw new IllegalStateException("Approved risk-facts review is missing for " + scenarioId);
                }
                System.setProperty("pilot.approvedRiskFactsReview", approvedReview.toString());
                byte exit;
                try {
                    Path cucumberOutput = output.resolve("cucumber-pilot-repeat")
                            .resolve(scenarioId + "-repeat-" + repeat + ".json");
                    exit = Main.run(new String[]{
                        "--glue", "com.raheel.agenticqa.bdd.steps",
                        "--glue", "com.raheel.agenticqa.bdd.hooks",
                        "--plugin", "summary",
                        "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                        "--plugin", "json:" + cucumberOutput,
                        "--tags", tag,
                        "classpath:features/pilot-candidates"
                    }, Thread.currentThread().getContextClassLoader());
                } finally {
                    System.clearProperty("pilot.repeat");
                    System.clearProperty("pilot.fullOutputDirectory");
                    System.clearProperty("pilot.approvedRiskFactsReview");
                }

                ExecutionStatus status = exit == 0 ? ExecutionStatus.PASSED : ExecutionStatus.INCOMPLETE;
                store.save(output, new ScenarioRunRecord(
                        scenarioId, repeat, status,
                        status == ExecutionStatus.INCOMPLETE ? "Cucumber execution or reset verification failed" : null,
                        Instant.now()));
                persisted++;
                if (status == ExecutionStatus.INCOMPLETE) {
                    throw new IllegalStateException("Pilot sequence stopped after incomplete run: "
                            + scenarioId + " repeat " + repeat);
                }
            }
        }

        assertEquals(50, persisted, "Exactly 50 pilot repeat records are required");
    }

    /**
     * Loads the explicit supervisor-reviewed scenario-to-evidence map. The
     * runner must fail before a browser starts if a scenario has no approved
     * review; this prevents UNKNOWN risk facts from being silently used for a
     * new measurement run.
     */
    private static Map<String, Path> loadApprovedReviewMap() {
        Path mapPath = Path.of(System.getProperty("pilot.approvedRiskFactsMap",
                "config/comparison-review-map.properties"));
        if (!Files.isRegularFile(mapPath)) {
            throw new IllegalStateException("Approved risk-facts review map not found: " + mapPath);
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(mapPath)) {
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read approved risk-facts review map: " + mapPath, exception);
        }
        Map<String, Path> reviews = new LinkedHashMap<>();
        for (String scenarioId : SCENARIO_TAGS.stream().map(tag -> tag.substring(1)
                .replaceFirst("^scenario-", "")).toList()) {
            String review = properties.getProperty(scenarioId);
            if (review == null || review.isBlank()) {
                throw new IllegalStateException("Approved risk-facts review missing for " + scenarioId);
            }
            Path reviewPath = Path.of(review.trim());
            if (!Files.isRegularFile(reviewPath)) {
                throw new IllegalStateException("Approved risk-facts review file not found for "
                        + scenarioId + ": " + reviewPath);
            }
            reviews.put(scenarioId, reviewPath);
        }
        return reviews;
    }

    /**
     * A pilot result directory is an append-only evidence boundary. Reusing a
     * directory containing prior runs would mix datasets and make the 50-run
     * acceptance result unverifiable, so the runner fails before execution.
     */
    static void prepareAuthoritativeOutput(Path output) {
        try {
            if (Files.exists(output)) {
                try (var entries = Files.list(output)) {
                    if (entries.findAny().isPresent()) {
                        throw new IllegalStateException("Pilot output directory must be new or empty: " + output);
                    }
                }
            } else {
                Files.createDirectories(output);
            }
            Files.createDirectories(output.resolve("full"));
            Files.createDirectories(output.resolve("cucumber-pilot-repeat"));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to prepare pilot output directory: " + output, exception);
        }
    }
}
