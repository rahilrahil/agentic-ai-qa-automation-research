package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic 2-app x 4-category x 10-slot planning matrix; slot content is filled later.
 * Only applications listed in RESEARCH_APPLICATIONS receive matrix slots; additional applications
 * registered in ApplicationUnderTest for framework use do not automatically enter the matrix.
 */
public final class ScenarioMatrix {
    public static final int SLOTS_PER_CATEGORY_AND_APPLICATION = 10;

    // OrangeHRM withdrawn 9 December 2026 (supervisor approved, DEC-01 change-control 2026-12-09-DEC-01).
    // PetClinic replaces it as the second research application.
    /** Applications that have been formally onboarded for research scenario design. */
    public static final java.util.Set<ApplicationUnderTest> RESEARCH_APPLICATIONS =
            java.util.Collections.unmodifiableSet(java.util.EnumSet.of(
                    ApplicationUnderTest.JUICE_SHOP, ApplicationUnderTest.SPRING_PET_CLINIC));

    private ScenarioMatrix() {
    }

    public static List<ScenarioSlot> create(DatasetGroup group) {
        List<ScenarioSlot> slots = new ArrayList<>();
        String prefix = switch (group) {
            case DEVELOPMENT -> "DEV";
            case PILOT -> "PILOT";
            case HELD_OUT -> "HOLD";
        };
        for (ApplicationUnderTest application : RESEARCH_APPLICATIONS) {
            for (FailureCategory category : FailureCategory.values()) {
                if (category == FailureCategory.MIXED_OR_UNCLEAR) {
                    continue;
                }
                for (int ordinal = 1; ordinal <= SLOTS_PER_CATEGORY_AND_APPLICATION; ordinal++) {
                    String id = "%s-%s-%s-%02d".formatted(prefix, application, category, ordinal);
                    slots.add(new ScenarioSlot(id, application, group, category, ordinal));
                }
            }
        }
        return List.copyOf(slots);
    }

    public record ScenarioSlot(String id, ApplicationUnderTest application, DatasetGroup datasetGroup,
                               FailureCategory failureCategory, int ordinal) {
    }
}
