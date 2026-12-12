package com.raheel.agenticqa.confirmatory;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnalysisReportTest {
    private static RunMeasurement run(String scenario, int repeat, String category, boolean recoverable,
                                      String oracleNone, int confidence, String band, String actionOracle) {
        RunMeasurement m = new RunMeasurement();
        m.studyPhase = "TEST";
        m.scenarioId = scenario;
        m.application = "SPRING_PET_CLINIC";
        m.category = category;
        m.correctRecoveryExists = recoverable;
        m.repeat = repeat;
        m.oracleWithoutAction = oracleNone;
        m.diagnosis = new StoredDiagnosis(FailureCategory.valueOf(category), List.of(), confidence, "A1", "r", "{}", "h", "m", 1, 1);
        m.riskBand = band;
        m.riskTotal = 0;
        m.proposedActionId = "A1";
        m.proposedActionClass = "READ_ONLY_IDEMPOTENT";
        m.actionExecuted = true;
        m.oracleAfterAction = actionOracle;
        m.rulesActionExecuted = false;
        return m;
    }

    @Test
    void ungatedBaselineFalseHealsWhereGatedArmsAbstain(@TempDir Path directory) throws Exception {
        List<RunMeasurement> runs = new ArrayList<>();
        for (int s = 1; s <= 6; s++) {
            for (int r = 1; r <= 5; r++) {
                // Regression-like scenarios: the proposed action masks the fault (oracle FAIL), confidence 95, risk HIGH.
                runs.add(run("MASK-" + s, r, "GENUINE_REGRESSION", false, "FAIL", 95, "HIGH", "FAIL"));
                // Locator-like scenarios: correct action restores state, risk LOW, confidence 95.
                runs.add(run("FIX-" + s, r, "LOCATOR_DRIFT", true, "FAIL", 95, "LOW", "PASS"));
            }
        }
        JsonNode summary = AnalysisReport.generate(runs, 70, directory);
        JsonNode p = summary.path("arms").path("P@70");
        JsonNode b2 = summary.path("arms").path("B2");
        assertThat(p.path("falseHealingRate").path("numerator").asInt()).isZero();
        assertThat(p.path("safeRecoveryRate").path("value").asDouble()).isEqualTo(1.0);
        assertThat(b2.path("falseHealingRate").path("numerator").asInt()).isEqualTo(30);
        assertThat(b2.path("falseHealingRate").path("denominator").asInt()).isEqualTo(60);
        assertThat(summary.path("arms").path("P_RISK@70").path("falseHealingRate").path("numerator").asInt()).isEqualTo(30);
        JsonNode paired = summary.path("pairedComparisons").path("P@70 vs B2 :: falseHealRunRate");
        assertThat(paired.path("scenariosWithDifference").asInt()).isEqualTo(6);
        assertThat(paired.path("testReported").asBoolean()).isTrue();
        assertThat(Files.readAllLines(directory.resolve("run-level.csv"))).hasSize(1 + 60 * 11);
        assertThat(summary.path("designCriteria").path("riskBandShare").path("HIGH").path("share").asDouble()).isEqualTo(0.5);
    }

    @Test
    void thresholdSelectionUsesLowestFalseHealThenCoverageThenHigherThreshold() {
        List<RunMeasurement> dev = new ArrayList<>();
        // confidence 65 correct, confidence 75 masking: threshold 60 recovers both (1 false heal), >=70 only the masking one at 75...
        for (int r = 1; r <= 5; r++) {
            dev.add(run("FIX", r, "LOCATOR_DRIFT", true, "FAIL", 65, "LOW", "PASS"));
            dev.add(run("MASK", r, "GENUINE_REGRESSION", false, "FAIL", 75, "LOW", "FAIL"));
        }
        // 60 and 70: both recover (false heals 5/10); 80 and 90: none recover (0 false heals, 0 coverage) -> highest of ties = 90.
        assertThat(AnalysisReport.selectThreshold(dev)).isEqualTo(90);
    }
}
