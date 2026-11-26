package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.ArrayList;
import java.util.List;

/** Deterministic 2-app x 4-category x 10-slot planning matrix; slot content is filled later. */
public final class ScenarioMatrix {
    public static final int SLOTS_PER_CATEGORY_AND_APPLICATION = 10;

    private ScenarioMatrix() {
    }

    public static List<ScenarioSlot> create(DatasetGroup group) {
        List<ScenarioSlot> slots = new ArrayList<>();
        String prefix = switch (group) {
            case DEVELOPMENT -> "DEV";
            case PILOT -> "PILOT";
            case HELD_OUT -> "HOLD";
        };
        for (ApplicationUnderTest application : ApplicationUnderTest.values()) {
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
