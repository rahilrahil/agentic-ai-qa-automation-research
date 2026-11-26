package com.raheel.agenticqa.faults;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.Objects;

/** Versioned, auditable description of one controlled fault variant. */
public record FaultVariantDefinition(
        String id,
        ApplicationUnderTest application,
        FailureCategory category,
        String testedFlow,
        String activationArtifact,
        String verificationStep,
        String resetProcedure,
        String oracleProcedure,
        boolean groundTruthHidden
) {
    public FaultVariantDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
        Objects.requireNonNull(application, "application is required");
        Objects.requireNonNull(category, "category is required");
        if (category == FailureCategory.MIXED_OR_UNCLEAR) {
            throw new IllegalArgumentException("mixed/unclear is not a scored variant");
        }
        requireText(testedFlow, "testedFlow");
        requireText(activationArtifact, "activationArtifact");
        requireText(verificationStep, "verificationStep");
        requireText(resetProcedure, "resetProcedure");
        requireText(oracleProcedure, "oracleProcedure");
        if (!groundTruthHidden) throw new IllegalArgumentException("groundTruthHidden must be true");
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
    }
}
