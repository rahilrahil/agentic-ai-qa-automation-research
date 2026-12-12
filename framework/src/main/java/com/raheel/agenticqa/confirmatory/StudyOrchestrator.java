package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.config.FrameworkConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.openqa.selenium.WebDriver;

/**
 * Runs a set of scenarios as one uninterrupted study phase.
 *
 * <p>Scenario groups run in a seeded random order; all repeats of a scenario run consecutively because
 * activating a fault can take minutes (a frontend rebuild). Before a group the baseline is restored and
 * verified, after it the baseline is restored again, so a fault can never leak into the next group (the
 * pilot's timing runs executed on a frontend that still carried a locator fault). A run that ends in an
 * execution error is repeated once with the same seed; a second error is kept as EXECUTION_ERROR. The
 * study is resumable: runs whose {@code run.json} exists are not repeated and never overwritten.
 */
public final class StudyOrchestrator {
    private final FrameworkConfig config;
    private final FaultController faults;
    private final StudyRunner runner;
    private final Path outputRoot;
    private final int repeats;
    private final long baseSeed;
    private final HaltRule haltRule;

    public StudyOrchestrator(FrameworkConfig config, FaultController faults, StudyRunner runner, Path outputRoot,
                             int repeats, long baseSeed, HaltRule haltRule) {
        this.config = config;
        this.faults = faults;
        this.runner = runner;
        this.outputRoot = outputRoot;
        this.repeats = repeats;
        this.baseSeed = baseSeed;
        this.haltRule = haltRule;
    }

    public List<RunMeasurement> run(List<ConfirmatoryScenario> scenarios) throws IOException {
        List<ConfirmatoryScenario> ordered = new ArrayList<>(scenarios);
        Collections.shuffle(ordered, new Random(baseSeed));
        Files.createDirectories(outputRoot);
        Files.writeString(outputRoot.resolve("execution-order.txt"),
                String.join("\n", ordered.stream().map(ConfirmatoryScenario::id).toList()) + "\n");
        List<RunMeasurement> results = new ArrayList<>();
        for (ConfirmatoryScenario scenario : ordered) {
            results.addAll(runGroup(scenario));
        }
        return results;
    }

    private List<RunMeasurement> runGroup(ConfirmatoryScenario scenario) throws IOException {
        List<RunMeasurement> group = new ArrayList<>();
        List<Integer> pending = new ArrayList<>();
        for (int repeat = 1; repeat <= repeats; repeat++) {
            Path file = outputRoot.resolve(scenario.id()).resolve(String.format("repeat-%02d", repeat)).resolve("run.json");
            if (Files.isRegularFile(file)) group.add(RunMeasurement.read(file));
            else pending.add(repeat);
        }
        if (pending.isEmpty()) return group;

        FaultController.Endpoint baseline = faults.baseline(scenario.application());
        requireBaseline(scenario, baseline, "before");
        FaultController.Endpoint endpoint = faults.activate(scenario.faultId());
        for (int repeat : pending) {
            long seed = baseSeed + 1_000L * Math.abs(scenario.id().hashCode() % 1_000_000) + repeat;
            RunMeasurement run = runner.runOnce(scenario, repeat, seed, endpoint);
            if (run.errorCause != null && !run.errorFatal) {
                Path file = outputRoot.resolve(scenario.id()).resolve(String.format("repeat-%02d", repeat)).resolve("run.json");
                Files.move(file, file.resolveSibling("run-attempt1-error.json"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                endpoint = faults.resetState(scenario.faultId());
                run = runner.runOnce(scenario, repeat, seed, endpoint);
            }
            group.add(run);
            Optional<String> halt = haltRule.observe(run);
            if (halt.isPresent()) {
                Files.writeString(outputRoot.resolve("HALTED.txt"), halt.get() + "\n");
                throw new StudyHaltedException(halt.get());
            }
        }
        FaultController.Endpoint restored = faults.baseline(scenario.application());
        requireBaseline(scenario, restored, "after");
        return group;
    }

    private void requireBaseline(ConfirmatoryScenario scenario, FaultController.Endpoint endpoint, String when) {
        WebDriver driver = new com.raheel.agenticqa.core.browser.DriverFactory().create(config.runtime());
        try {
            ScenarioContext context = new ScenarioContext(driver, endpoint.browserBaseUrl(), endpoint.directBaseUrl(),
                    config.application(scenario.application()), config.runtime().standardTimeoutSeconds(),
                    new IndependentChannel(), outputRoot);
            BaselineVerification verification = scenario.verifyBaseline(context);
            if (!verification.verified()) {
                throw new StudyHaltedException("baseline verification failed " + when + " group "
                        + scenario.id() + ": " + verification.detail());
            }
        } finally {
            try { driver.quit(); } catch (RuntimeException ignored) { }
        }
    }
}
