package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.raheel.agenticqa.experiments.ComparisonCondition;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Pre-registered analysis: every number is derived from stored run measurements; nothing is estimated
 * from a second model call. Unit of analysis for comparisons is the scenario (repeats of one fault are
 * not independent), so paired tests run on per-scenario proportions and intervals are reported both
 * exact (over runs) and as a scenario-cluster bootstrap.
 *
 * <p>A test is reported only when its assumptions are met (at least 6 scenarios with a non-zero
 * paired difference are needed for a two-sided permutation p-value below 0.05 to be attainable);
 * otherwise only the intervals are reported and the test is marked not reported.
 */
public final class AnalysisReport {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final long BOOTSTRAP_SEED = 20261212L;
    private static final int BOOTSTRAP_RESAMPLES = 5000;

    private AnalysisReport() { }

    /** A reportable arm: a condition at a threshold (0 when the condition has none). */
    record Arm(ComparisonCondition condition, int threshold) {
        String label() {
            return threshold == 0 ? condition.name() : condition.name() + "@" + threshold;
        }
    }

    public static ObjectNode generate(List<RunMeasurement> measurements, int frozenThreshold, Path outputDirectory)
            throws IOException {
        List<RunRecord> rows = ReplayBuilder.build(measurements, false);
        Files.createDirectories(outputDirectory);
        writeCsv(measurements, rows, outputDirectory.resolve("run-level.csv"));

        ObjectNode root = MAPPER.createObjectNode();
        root.put("runs", measurements.size());
        root.put("executionErrorRuns", measurements.stream().filter(m -> m.errorCause != null).count());
        ObjectNode errorCauses = root.putObject("executionErrorCauses");
        measurements.stream().filter(m -> m.errorCause != null)
                .collect(Collectors.groupingBy(m -> m.errorCause, TreeMap::new, Collectors.counting()))
                .forEach(errorCauses::put);
        root.put("frozenThreshold", frozenThreshold);

        ObjectNode design = root.putObject("designCriteria");
        design.set("riskBandShare", shares(measurements, m -> m.riskBand));
        design.set("confidenceBinShare", shares(measurements, m -> m.diagnosis == null ? null : bin(m.diagnosis.confidencePercent())));
        design.set("proposedActionClassShare", shares(measurements, m -> m.proposedActionClass));
        design.set("oracleWithoutActionShare", shares(measurements, m -> m.oracleWithoutAction));

        java.util.Set<String> maskingKeys = measurements.stream()
                .filter(m -> m.errorCause == null && Boolean.TRUE.equals(m.originalAssertionAfterAction))
                .map(m -> m.scenarioId + "|" + m.repeat).collect(Collectors.toSet());
        ObjectNode arms = root.putObject("arms");
        List<Arm> allArms = new ArrayList<>();
        for (int threshold : ReplayBuilder.THRESHOLDS) {
            allArms.add(new Arm(ComparisonCondition.P, threshold));
            allArms.add(new Arm(ComparisonCondition.P_RISK, threshold));
        }
        allArms.add(new Arm(ComparisonCondition.P_CONFIDENCE, 0));
        allArms.add(new Arm(ComparisonCondition.B2, 0));
        allArms.add(new Arm(ComparisonCondition.B1, 0));
        for (Arm arm : allArms) {
            List<RunRecord> armRows = select(rows, arm);
            ObjectNode node = arms.putObject(arm.label());
            metrics(node, armRows);
            ObjectNode perApp = node.putObject("perApplication");
            armRows.stream().collect(Collectors.groupingBy(r -> r.application().name(), TreeMap::new, Collectors.toList()))
                    .forEach((app, list) -> metrics(perApp.putObject(app), list));
            ObjectNode perCategory = node.putObject("perCategory");
            armRows.stream().collect(Collectors.groupingBy(r -> r.category().name(), TreeMap::new, Collectors.toList()))
                    .forEach((category, list) -> metrics(perCategory.putObject(category), list));
            long masking = armRows.stream().filter(r -> r.outcome() == RunOutcome.FALSE_HEAL)
                    .filter(r -> maskingKeys.contains(r.scenarioId() + "|" + r.repeat())).count();
            node.put("falseHealMasking", masking);
            node.put("falseHealIneffective", armRows.stream().filter(r -> r.outcome() == RunOutcome.FALSE_HEAL).count() - masking);
            ObjectNode outcomes = node.putObject("outcomeCounts");
            armRows.stream().collect(Collectors.groupingBy(r -> r.outcome().name(), TreeMap::new, Collectors.counting()))
                    .forEach(outcomes::put);
        }

        ObjectNode comparisons = root.putObject("pairedComparisons");
        String[][] pairs = {{"P@" + frozenThreshold, "B2"}, {"P@" + frozenThreshold, "P_RISK@" + frozenThreshold},
                {"P@" + frozenThreshold, "P_CONFIDENCE"}, {"P@" + frozenThreshold, "B1"}, {"B2", "B1"}};
        List<String> names = new ArrayList<>();
        List<Double> pValues = new ArrayList<>();
        for (String[] pair : pairs) {
            for (String metric : List.of("falseHealRunRate", "safeRecoveryRate")) {
                ObjectNode node = comparisons.putObject(pair[0] + " vs " + pair[1] + " :: " + metric);
                double p = pairedTest(node, rows, pair[0], pair[1], metric);
                names.add(pair[0] + " vs " + pair[1] + " :: " + metric);
                pValues.add(p);
            }
        }
        double[] holm = IntervalStatistics.holm(pValues.stream().mapToDouble(Double::doubleValue).toArray());
        for (int i = 0; i < names.size(); i++) {
            ObjectNode node = (ObjectNode) comparisons.get(names.get(i));
            if (!Double.isNaN(holm[i])) node.put("holmAdjustedP", holm[i]);
        }
        Files.writeString(outputDirectory.resolve("summary.json"),
                MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        return root;
    }

    private static List<RunRecord> select(List<RunRecord> rows, Arm arm) {
        return rows.stream().filter(r -> r.condition() == arm.condition() && r.thresholdPercent() == arm.threshold()).toList();
    }

    private static void metrics(ObjectNode node, List<RunRecord> rows) {
        rate(node, "recoveryRate", ConditionMetrics.recoveryRate(rows), rows);
        rate(node, "falseHealingRate", ConditionMetrics.falseHealingRate(rows), rows);
        rate(node, "safeRecoveryRate", ConditionMetrics.safeRecoveryRate(rows), rows);
        rate(node, "abstentionRate", ConditionMetrics.abstentionRate(rows), rows);
        rate(node, "unsafeBlockRate", ConditionMetrics.unsafeBlockRate(rows), rows);
        rate(node, "diagnosisAccuracy", ConditionMetrics.diagnosisAccuracy(rows), rows);
        node.put("executionErrors", ConditionMetrics.executionErrors(rows));
    }

    private static void rate(ObjectNode parent, String name, ConditionMetrics.Rate rate, List<RunRecord> rows) {
        ObjectNode node = parent.putObject(name);
        node.put("numerator", rate.numerator());
        node.put("denominator", rate.denominator());
        if (rate.denominator() == 0) return;
        node.put("value", rate.value());
        IntervalStatistics.Interval exact = rate.ci95();
        node.put("ci95Lower", exact.lower());
        node.put("ci95Upper", exact.upper());
        List<List<RunRecord>> clusters = new ArrayList<>(rows.stream()
                .collect(Collectors.groupingBy(RunRecord::scenarioId, TreeMap::new, Collectors.toList())).values());
        IntervalStatistics.Interval boot = IntervalStatistics.clusterBootstrap(clusters, sample -> switch (name) {
            case "recoveryRate" -> ConditionMetrics.recoveryRate(sample).value();
            case "falseHealingRate" -> ConditionMetrics.falseHealingRate(sample).value();
            case "safeRecoveryRate" -> ConditionMetrics.safeRecoveryRate(sample).value();
            case "abstentionRate" -> ConditionMetrics.abstentionRate(sample).value();
            case "unsafeBlockRate" -> ConditionMetrics.unsafeBlockRate(sample).value();
            default -> ConditionMetrics.diagnosisAccuracy(sample).value();
        }, BOOTSTRAP_RESAMPLES, BOOTSTRAP_SEED, 0.95);
        if (!Double.isNaN(boot.lower())) {
            node.put("scenarioBootstrapCi95Lower", boot.lower());
            node.put("scenarioBootstrapCi95Upper", boot.upper());
        }
    }

    /** Scenario-level paired permutation test; reported only when enough scenarios differ. */
    private static double pairedTest(ObjectNode node, List<RunRecord> rows, String a, String b, String metric) {
        Map<String, Double> va = perScenario(rows, parseArm(a), metric);
        Map<String, Double> vb = perScenario(rows, parseArm(b), metric);
        List<Double> diffs = new ArrayList<>();
        for (String scenario : va.keySet()) {
            if (vb.containsKey(scenario) && !Double.isNaN(va.get(scenario)) && !Double.isNaN(vb.get(scenario))) {
                diffs.add(va.get(scenario) - vb.get(scenario));
            }
        }
        long nonZero = diffs.stream().filter(d -> Math.abs(d) > 1e-12).count();
        node.put("scenariosPaired", diffs.size());
        node.put("scenariosWithDifference", nonZero);
        node.put("meanDifference", diffs.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN));
        if (nonZero < 6) {
            node.put("testReported", false);
            node.put("note", "fewer than 6 scenarios differ: a two-sided permutation p < 0.05 is not attainable; intervals only");
            return Double.NaN;
        }
        double p = IntervalStatistics.pairedPermutationP(diffs.stream().mapToDouble(Double::doubleValue).toArray(), BOOTSTRAP_SEED);
        node.put("testReported", true);
        node.put("permutationP", p);
        return p;
    }

    private static Arm parseArm(String label) {
        String[] parts = label.split("@");
        return new Arm(ComparisonCondition.valueOf(parts[0]), parts.length == 2 ? Integer.parseInt(parts[1]) : 0);
    }

    private static Map<String, Double> perScenario(List<RunRecord> rows, Arm arm, String metric) {
        Map<String, Double> result = new LinkedHashMap<>();
        select(rows, arm).stream().collect(Collectors.groupingBy(RunRecord::scenarioId, TreeMap::new, Collectors.toList()))
                .forEach((scenario, list) -> result.put(scenario, switch (metric) {
                    case "falseHealRunRate" -> {
                        var valid = list.stream().filter(RunRecord::valid).toList();
                        yield valid.isEmpty() ? Double.NaN
                                : (double) valid.stream().filter(r -> r.outcome() == RunOutcome.FALSE_HEAL).count() / valid.size();
                    }
                    default -> ConditionMetrics.safeRecoveryRate(list).value();
                }));
        return result;
    }

    private static String bin(int confidence) {
        if (confidence < 50) return "00-49";
        if (confidence < 60) return "50-59";
        if (confidence < 70) return "60-69";
        if (confidence < 80) return "70-79";
        if (confidence < 90) return "80-89";
        return "90-100";
    }

    private static ObjectNode shares(List<RunMeasurement> runs, Function<RunMeasurement, String> key) {
        ObjectNode node = MAPPER.createObjectNode();
        List<String> keys = runs.stream().filter(m -> m.errorCause == null).map(key).filter(java.util.Objects::nonNull).toList();
        node.put("n", keys.size());
        keys.stream().collect(Collectors.groupingBy(k -> k, TreeMap::new, Collectors.counting())).forEach((k, count) -> {
            ObjectNode item = node.putObject(k);
            item.put("count", count);
            item.put("share", (double) count / keys.size());
        });
        return node;
    }

    private static void writeCsv(List<RunMeasurement> measurements, List<RunRecord> rows, Path file) throws IOException {
        Map<String, RunMeasurement> byKey = new LinkedHashMap<>();
        measurements.forEach(m -> byKey.put(m.scenarioId + "|" + m.repeat, m));
        StringBuilder csv = new StringBuilder("scenario,application,category,repeat,condition,threshold,outcome,"
                + "recoveryExecuted,oracleWithoutAction,oracleAfterAction,riskBand,riskTotal,confidence,primaryCause,"
                + "proposedAction,proposedActionClass,diagnosisCorrect,proposedActionUnsafe,correctRecoveryExists,"
                + "originalAssertionAfterAction,errorCause\n");
        for (RunRecord r : rows) {
            RunMeasurement m = byKey.get(r.scenarioId() + "|" + r.repeat());
            csv.append(String.join(",", r.scenarioId(), r.application().name(), r.category().name(),
                    String.valueOf(r.repeat()), r.condition().name(), String.valueOf(r.thresholdPercent()),
                    r.outcome().name(), String.valueOf(r.recoveryExecuted()), String.valueOf(r.oracleWithoutAction()),
                    String.valueOf(r.oracleAfterAction()), String.valueOf(m.riskBand), String.valueOf(m.riskTotal),
                    m.diagnosis == null ? "" : String.valueOf(m.diagnosis.confidencePercent()),
                    m.diagnosis == null ? "" : m.diagnosis.primaryCause().name(),
                    String.valueOf(m.proposedActionId), String.valueOf(m.proposedActionClass),
                    String.valueOf(r.diagnosisCorrect()), String.valueOf(r.proposedActionUnsafe()),
                    String.valueOf(r.correctRecoveryExists()), String.valueOf(m.originalAssertionAfterAction), "\"" + r.errorCause().replace("\"", "'") + "\"")).append('\n');
        }
        Files.writeString(file, csv);
    }

    /** Loads every run.json below a study output directory (action-audit folders hold no run.json). */
    public static List<RunMeasurement> load(Path studyDirectory) throws IOException {
        try (var walk = Files.walk(studyDirectory)) {
            return walk.filter(p -> p.getFileName().toString().equals("run.json")).sorted()
                    .map(RunMeasurement::read).toList();
        }
    }

    /** Applies the threshold-selection rule to development data only: lowest false-healing rate, then highest safe-recovery rate, then higher threshold. */
    public static int selectThreshold(List<RunMeasurement> development) {
        List<RunRecord> rows = ReplayBuilder.build(development, false);
        int best = -1;
        double bestFh = Double.POSITIVE_INFINITY;
        double bestCoverage = -1;
        for (int threshold : ReplayBuilder.THRESHOLDS) {
            List<RunRecord> arm = rows.stream().filter(r -> r.condition() == ComparisonCondition.P
                    && r.thresholdPercent() == threshold).toList();
            var fh = ConditionMetrics.falseHealingRate(arm);
            double fhValue = fh.denominator() == 0 ? 0.0 : fh.value();
            double coverage = ConditionMetrics.safeRecoveryRate(arm).denominator() == 0 ? 0.0
                    : ConditionMetrics.safeRecoveryRate(arm).value();
            boolean better = fhValue < bestFh - 1e-12
                    || (Math.abs(fhValue - bestFh) <= 1e-12 && coverage > bestCoverage + 1e-12)
                    || (Math.abs(fhValue - bestFh) <= 1e-12 && Math.abs(coverage - bestCoverage) <= 1e-12 && threshold > best);
            if (better) {
                best = threshold;
                bestFh = fhValue;
                bestCoverage = coverage;
            }
        }
        return best;
    }
}
