package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class PermittedRiskEvidenceSourceTest {
    @Test
    void whitelistContainsNoOracleOrGroundTruthSource() {
        assertThat(Arrays.stream(PermittedRiskEvidenceSource.values())
                .map(Enum::name)
                .anyMatch(name -> name.contains("ORACLE") || name.contains("GROUND")))
                .isFalse();
    }
}
