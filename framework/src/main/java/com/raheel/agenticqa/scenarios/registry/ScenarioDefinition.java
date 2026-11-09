package com.raheel.agenticqa.scenarios.registry;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.core.model.ImplementationStatus;

import java.util.List;
import java.util.Map;

/** Complete card-14 record for one independent scenario. */
public record ScenarioDefinition(
        String id,
        ApplicationUnderTest application,
        DatasetGroup datasetGroup,
        FailureCategory failureCategory,
        String title,
        List<String> preconditions,
        IntendedAction intendedAction,
        String expectedResult,
        String oracleMethod,
        List<String> resetInstructions,
        Map<String, Boolean> evidenceAvailability,
        boolean recoveryEligible,
        ImplementationStatus implementationStatus
) {
}

