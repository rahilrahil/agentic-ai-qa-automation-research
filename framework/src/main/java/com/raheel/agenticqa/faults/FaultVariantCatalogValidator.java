package com.raheel.agenticqa.faults;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ensures the committed catalogue is complete enough to enter controlled scenario design. */
public final class FaultVariantCatalogValidator {
    public ValidationResult validate(List<FaultVariantDefinition> variants) {
        Set<String> ids = new HashSet<>();
        Set<String> coverage = new HashSet<>();
        List<String> errors = new java.util.ArrayList<>();
        for (FaultVariantDefinition variant : variants) {
            if (!ids.add(variant.id())) errors.add("Duplicate variant ID: " + variant.id());
            coverage.add(variant.application() + "/" + variant.category());
        }
        // Check completeness only for applications that appear in the catalog.
        // A new application added to ApplicationUnderTest for framework use
        // is not required to have fault variants until it enters research.
        java.util.EnumSet<ApplicationUnderTest> catalogApps =
                java.util.EnumSet.noneOf(ApplicationUnderTest.class);
        for (FaultVariantDefinition variant : variants) {
            catalogApps.add(variant.application());
        }
        for (ApplicationUnderTest app : catalogApps) {
            for (FailureCategory category : FailureCategory.values()) {
                if (category != FailureCategory.MIXED_OR_UNCLEAR && !coverage.contains(app + "/" + category)) {
                    errors.add("Missing variant coverage: " + app + "/" + category);
                }
            }
        }
        return new ValidationResult(errors);
    }

    public record ValidationResult(List<String> errors) {
        public boolean valid() { return errors.isEmpty(); }
    }
}
