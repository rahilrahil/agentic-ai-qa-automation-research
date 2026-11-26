package com.raheel.agenticqa.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SafeDiagnosisParserTest {
    private final SafeDiagnosisParser parser = new SafeDiagnosisParser();

    @Test
    void acceptsOnlyTheBoundedStructuredDiagnosis() {
        SafeDiagnosisParser.ParseResult result = parser.parse("""
                {"primaryCause":"TIMING","alternatives":["ENVIRONMENT_FAILURE"],"confidencePercent":82,
                 "evidenceReason":"The readiness delay exceeded the configured limit."}
                """);

        assertThat(result.diagnosis()).isPresent();
        assertThat(result.diagnosis().orElseThrow().confidencePercent()).isEqualTo(82);
    }

    @Test
    void abstainsOnMissingMalformedOrUnsafeOutput() {
        assertThat(parser.parse(null).abstained()).isTrue();
        assertThat(parser.parse("not-json").abstained()).isTrue();
        assertThat(parser.parse("{\"primaryCause\":\"TIMING\",\"alternatives\":[],\"confidencePercent\":101,\"evidenceReason\":\"x\"}").abstained()).isTrue();
        assertThat(parser.parse("{\"primaryCause\":\"TIMING\",\"alternatives\":[\"LOCATOR_DRIFT\",\"ENVIRONMENT_FAILURE\",\"MIXED_OR_UNCLEAR\"],\"confidencePercent\":80,\"evidenceReason\":\"x\"}").abstained()).isTrue();
    }
}
