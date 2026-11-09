package com.raheel.agenticqa.scenarios.registry;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.core.model.ImplementationStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioRegisterValidatorTest {
    private final ScenarioRegisterValidator validator = new ScenarioRegisterValidator();

    @Test
    void acceptsTheDevelopmentRegisterShippedWithTheFramework() {
        ScenarioRegister register = new ScenarioRegisterLoader()
                .loadClasspath("scenarios/development-scenarios.yaml");

        ValidationResult result = validator.validate(register);

        assertThat(result.issues()).isEmpty();
    }

    @Test
    void reportsDuplicateIdsAndMissingResetInstructions() {
        ScenarioDefinition first = validScenario("DEV-DUPLICATE-001");
        ScenarioDefinition duplicate = new ScenarioDefinition(
                first.id(), first.application(), first.datasetGroup(), first.failureCategory(),
                first.title(), first.preconditions(), first.intendedAction(), first.expectedResult(),
                first.oracleMethod(), List.of(), first.evidenceAvailability(),
                first.recoveryEligible(), first.implementationStatus());

        ValidationResult result = validator.validate(new ScenarioRegister(List.of(first, duplicate)));

        assertThat(result.issues())
                .extracting(ValidationIssue::message)
                .contains("Duplicate scenario ID", "At least one non-blank value is required");
    }

    @Test
    void requiresTheDatasetGroupToMatchTheIdPrefix() {
        ScenarioDefinition source = validScenario("DEV-PREFIX-001");
        ScenarioDefinition invalid = new ScenarioDefinition(
                source.id(), source.application(), DatasetGroup.HELD_OUT, source.failureCategory(),
                source.title(), source.preconditions(), source.intendedAction(), source.expectedResult(),
                source.oracleMethod(), source.resetInstructions(), source.evidenceAvailability(),
                source.recoveryEligible(), source.implementationStatus());

        ValidationResult result = validator.validate(new ScenarioRegister(List.of(invalid)));

        assertThat(result.issues()).extracting(ValidationIssue::field).contains("datasetGroup");
    }

    private ScenarioDefinition validScenario(String id) {
        return new ScenarioDefinition(
                id,
                ApplicationUnderTest.ORANGE_HRM,
                DatasetGroup.DEVELOPMENT,
                FailureCategory.LOCATOR_DRIFT,
                "Validator test scenario",
                List.of("Baseline is available"),
                new IntendedAction("Login form", "Username", "Enter value"),
                "Value is accepted",
                "Development-only placeholder",
                List.of("Clear the form"),
                Map.of("failedStep", true),
                true,
                ImplementationStatus.DRAFT);
    }
}

