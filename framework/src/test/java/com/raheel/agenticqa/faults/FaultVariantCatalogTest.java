package com.raheel.agenticqa.faults;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FaultVariantCatalogTest {
    @Test
    void committedCatalogueHasAllApplicationAndCategoryCoverage() {
        var variants = new FaultVariantCatalog().loadClasspath("faults/controlled-fault-variants.yaml");
        assertThat(new FaultVariantCatalogValidator().validate(variants).valid()).isTrue();
        assertThat(variants).allMatch(FaultVariantDefinition::groundTruthHidden);
    }
}
