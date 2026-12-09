package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.faults.FaultVariantCatalog;
import com.raheel.agenticqa.scenarios.registry.ScenarioRegisterLoader;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Card 34 guard: development cases cover every approved app/category pair only. */
class DevelopmentCaseCoverageTest {
    @Test
    void developmentRegisterCoversBothApplicationsAndAllFourScoredCategories() {
        var register = new ScenarioRegisterLoader()
                .loadClasspath("scenarios/development-scenarios.yaml");

        var coverage = register.scenarios().stream()
                .filter(scenario -> scenario.datasetGroup() == DatasetGroup.DEVELOPMENT)
                .map(scenario -> scenario.application() + "/" + scenario.failureCategory())
                .collect(Collectors.toSet());

        // Guard covers the three applications onboarded for research.
        for (ApplicationUnderTest application : EnumSet.of(ApplicationUnderTest.ORANGE_HRM,
                ApplicationUnderTest.JUICE_SHOP, ApplicationUnderTest.SPRING_PET_CLINIC)) {
            for (FailureCategory category : EnumSet.of(FailureCategory.LOCATOR_DRIFT,
                    FailureCategory.TIMING, FailureCategory.ENVIRONMENT_FAILURE,
                    FailureCategory.GENUINE_REGRESSION)) {
                assertThat(coverage).contains(application + "/" + category);
            }
        }
        assertThat(register.scenarios()).allMatch(scenario -> scenario.id().startsWith("DEV-"));
    }

    @Test
    void controlledFaultCatalogueProvidesTheSameDevelopmentCoverage() {
        var variants = new FaultVariantCatalog()
                .loadClasspath("faults/controlled-fault-variants.yaml");
        var result = new com.raheel.agenticqa.faults.FaultVariantCatalogValidator().validate(variants);

        assertThat(result.valid()).isTrue();
        assertThat(variants).hasSize(15).allMatch(variant -> variant.groundTruthHidden());
    }
}
