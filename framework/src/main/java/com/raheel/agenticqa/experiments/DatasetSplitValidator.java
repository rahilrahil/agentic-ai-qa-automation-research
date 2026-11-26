package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.DatasetGroup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Rejects split assignments that could leak development/pilot cases into held-out evaluation. */
public final class DatasetSplitValidator {
    public ValidationResult validate(List<ScenarioMatrix.ScenarioSlot> slots) {
        List<String> errors = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        if (slots == null || slots.isEmpty()) {
            errors.add("No dataset slots were provided");
            return new ValidationResult(errors);
        }
        for (ScenarioMatrix.ScenarioSlot slot : slots) {
            if (slot == null || slot.id() == null || slot.datasetGroup() == null) {
                errors.add("Every slot needs an ID and dataset group");
                continue;
            }
            if (!ids.add(slot.id())) {
                errors.add("Duplicate scenario ID: " + slot.id());
            }
            String expectedPrefix = prefix(slot.datasetGroup());
            if (!slot.id().startsWith(expectedPrefix + "-")) {
                errors.add("Dataset prefix does not match group: " + slot.id());
            }
        }
        return new ValidationResult(errors);
    }

    private String prefix(DatasetGroup group) {
        return switch (group) {
            case DEVELOPMENT -> "DEV";
            case PILOT -> "PILOT";
            case HELD_OUT -> "HOLD";
        };
    }

    public record ValidationResult(List<String> errors) {
        public ValidationResult {
            errors = List.copyOf(errors);
        }

        public boolean valid() {
            return errors.isEmpty();
        }
    }
}
