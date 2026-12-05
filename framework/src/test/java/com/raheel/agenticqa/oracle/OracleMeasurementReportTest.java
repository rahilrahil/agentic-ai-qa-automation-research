package com.raheel.agenticqa.oracle;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class OracleMeasurementReportTest {
    @Test
    void reportsExplicitDenominatorsAndDoesNotCountPlanningJson() throws Exception {
        var root = Files.createTempDirectory("oracle-report-");
        Files.writeString(root.resolve("matrix-plan.json"), "[{\"condition\":\"P\"}]");
        Files.writeString(root.resolve("run-1.json"), """
                {"schemaVersion":"pilot-execution-v1","scenarioId":"S-ONE",
                 "oracle":{"executed":true,"outcome":"PASS"}}
                """);
        Files.writeString(root.resolve("run-2.json"), """
                {"schemaVersion":"pilot-execution-v1","scenarioId":"S-ONE",
                 "oracle":{"executed":true,"outcome":"UNKNOWN"}}
                """);
        Files.writeString(root.resolve("run-3.json"), """
                {"schemaVersion":"pilot-execution-v1","scenarioId":"S-TWO",
                 "oracle":{"executed":false,"outcome":"NOT_EXECUTED"}}
                """);

        var report = new OracleMeasurementReport().summarize(root);

        assertThat(report.denominator()).isEqualTo(3);
        assertThat(report.oracleExecuted()).isEqualTo(2);
        assertThat(report.pass()).isEqualTo(1);
        assertThat(report.fail()).isZero();
        assertThat(report.unknown()).isEqualTo(1);
        assertThat(report.notExecuted()).isEqualTo(1);
        assertThat(report.hasCompleteOracleCoverage()).isFalse();
        assertThat(report.scenarios().get("S-ONE").denominator()).isEqualTo(2);
        assertThat(report.scenarios().get("S-ONE").unknown()).isEqualTo(1);
        assertThat(report.scenarios().get("S-TWO").notExecuted()).isEqualTo(1);
    }
}
