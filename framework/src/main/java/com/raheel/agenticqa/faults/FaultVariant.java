package com.raheel.agenticqa.faults;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.Objects;

/** Explicit single-cause fault metadata; ground truth is never placed in agent evidence. */
public record FaultVariant(String id, ApplicationUnderTest application, FailureCategory category) {
    public FaultVariant {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Fault variant ID is required");
        }
        Objects.requireNonNull(application, "application is required");
        Objects.requireNonNull(category, "category is required");
        if (category == FailureCategory.MIXED_OR_UNCLEAR) {
            throw new IllegalArgumentException("Mixed or unclear cases cannot be primary variants");
        }
    }
}
