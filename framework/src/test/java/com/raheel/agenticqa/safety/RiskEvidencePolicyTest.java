package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEvidencePolicyTest {
    @Test
    void everyProposalFactorHasAnExplicitDefinition() {
        for (RiskFactor factor : RiskFactor.values()) {
            assertThat(RiskEvidencePolicy.definition(factor)).isNotBlank();
        }
    }
}
