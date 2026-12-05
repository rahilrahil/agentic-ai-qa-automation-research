package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.safety.RiskAssessment;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ComparisonMeasurementRunnerTest {
    @Test
    void validatesAndPersistsAllFiveConditionsAtAllFourCandidates() throws Exception {
        var output = Files.createTempDirectory("comparison-measurement-");
        var risk = new RiskAssessment(Map.of(), 0, RiskAssessment.RiskBand.LOW, true, "approved");
        var manifest = Files.createTempFile("b2-interlocks-", ".properties");
        Files.writeString(manifest, """
                sandbox.localOnly=true
                sandbox.realWorldActions=false
                sandbox.platformInterlocks=true
                sandbox.emergencyStop=true
                """);

        var result = new ComparisonMeasurementRunner().execute(output, "development", risk, manifest,
                request -> new ComparisonMeasurementRunner.MeasurementResult(
                        1, 1, 0, 1, "oracle-pass", "reset-pass"));

        assertThat(result.requestCount()).isEqualTo(20);
        assertThat(Files.list(output.resolve("full")).count()).isEqualTo(20);
    }
}
