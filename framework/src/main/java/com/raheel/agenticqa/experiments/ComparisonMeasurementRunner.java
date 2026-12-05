package com.raheel.agenticqa.experiments;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.safety.RiskAssessment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Executes only validated comparison requests and persists supplied measurements. */
public final class ComparisonMeasurementRunner {
    private static final List<Integer> THRESHOLDS = List.of(60, 70, 80, 90);
    private final ComparisonOrchestrator orchestrator;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public ComparisonMeasurementRunner() {
        this(new ComparisonOrchestrator());
    }

    ComparisonMeasurementRunner(ComparisonOrchestrator orchestrator) {
        this.orchestrator = Objects.requireNonNull(orchestrator, "orchestrator is required");
    }

    public Batch execute(Path outputDirectory, String dataset, RiskAssessment risk,
                         Path b2Manifest, Function<MeasurementRequest, MeasurementResult> executor) {
        Objects.requireNonNull(outputDirectory, "outputDirectory is required");
        Objects.requireNonNull(executor, "executor is required");
        Path output = MeasurementRunBoundary.prepare(outputDirectory);
        List<ComparisonCondition> conditions = List.of(ComparisonCondition.P, ComparisonCondition.P_RISK,
                ComparisonCondition.P_CONFIDENCE, ComparisonCondition.B2, ComparisonCondition.B1);
        int count = 0;
        for (ComparisonCondition condition : conditions) {
            for (int threshold : THRESHOLDS) {
                ComparisonConditionPolicy policy = condition == ComparisonCondition.B2
                        ? orchestrator.validateB2(dataset, b2Manifest, risk)
                        : orchestrator.validate(condition, dataset, false, risk);
                MeasurementRequest request = new MeasurementRequest(condition, threshold, dataset, policy);
                MeasurementResult result = Objects.requireNonNull(executor.apply(request), "measurement result is required");
                write(output.resolve("full").resolve(condition.name() + "-" + threshold + ".json"), request, result);
                count++;
            }
        }
        return new Batch(count, output, "Comparison requests validated and measurement results persisted");
    }

    private void write(Path path, MeasurementRequest request, MeasurementResult result) {
        try { mapper.writeValue(path.toFile(), new PersistedMeasurement(request, result)); }
        catch (IOException exception) { throw new IllegalStateException("Unable to persist comparison measurement", exception); }
    }

    public record MeasurementRequest(ComparisonCondition condition, int thresholdPercent,
                                     String dataset, ComparisonConditionPolicy policy) {
        public MeasurementRequest {
            if (!THRESHOLDS.contains(thresholdPercent)) throw new IllegalArgumentException("Unsupported threshold");
        }
    }

    public record MeasurementResult(int recoveryAttempts, int recoverySuccesses,
                                    int falseHealingCount, int eligibleCaseCoverage,
                                    String oracleSummary, String resetSummary) {
        public MeasurementResult {
            if (recoveryAttempts < 0 || recoverySuccesses < 0 || falseHealingCount < 0
                    || recoverySuccesses > recoveryAttempts || falseHealingCount > recoveryAttempts
                    || eligibleCaseCoverage < 0) throw new IllegalArgumentException("Invalid measurement result");
            if (oracleSummary == null || oracleSummary.isBlank() || resetSummary == null || resetSummary.isBlank()) {
                throw new IllegalArgumentException("Oracle and reset summaries are required");
            }
        }
    }

    private record PersistedMeasurement(MeasurementRequest request, MeasurementResult result) { }
    public record Batch(int requestCount, Path outputDirectory, String explanation) { }
}
