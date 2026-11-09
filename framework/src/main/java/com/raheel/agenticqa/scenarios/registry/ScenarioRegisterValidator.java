package com.raheel.agenticqa.scenarios.registry;

import com.raheel.agenticqa.core.model.DatasetGroup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Enforces card 14's minimum metadata before a scenario may enter pilot or evaluation planning.
 * Statistical allocation rules are deliberately deferred until the supervisor confirms them.
 */
public final class ScenarioRegisterValidator {
    private static final Pattern ID_PATTERN = Pattern.compile("^(DEV|PILOT|HOLD)-[A-Z0-9-]+$");

    public ValidationResult validate(ScenarioRegister register) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (register == null || register.scenarios() == null || register.scenarios().isEmpty()) {
            issues.add(new ValidationIssue("REGISTER", "scenarios", "At least one scenario is required"));
            return new ValidationResult(issues);
        }

        Set<String> identifiers = new HashSet<>();
        for (ScenarioDefinition scenario : register.scenarios()) {
            if (scenario == null) {
                issues.add(new ValidationIssue("UNKNOWN", "scenario", "Scenario entry must not be null"));
                continue;
            }
            String id = blank(scenario.id()) ? "UNKNOWN" : scenario.id();
            requireText(issues, id, "id", scenario.id());
            if (!blank(scenario.id()) && !ID_PATTERN.matcher(scenario.id()).matches()) {
                issues.add(new ValidationIssue(id, "id", "ID must start with DEV-, PILOT- or HOLD-"));
            }
            if (!blank(scenario.id()) && !identifiers.add(scenario.id())) {
                issues.add(new ValidationIssue(id, "id", "Duplicate scenario ID"));
            }
            requireObject(issues, id, "application", scenario.application());
            requireObject(issues, id, "datasetGroup", scenario.datasetGroup());
            requireObject(issues, id, "failureCategory", scenario.failureCategory());
            requireText(issues, id, "title", scenario.title());
            requireList(issues, id, "preconditions", scenario.preconditions());
            validateAction(issues, id, scenario.intendedAction());
            requireText(issues, id, "expectedResult", scenario.expectedResult());
            requireText(issues, id, "oracleMethod", scenario.oracleMethod());
            requireList(issues, id, "resetInstructions", scenario.resetInstructions());
            if (scenario.evidenceAvailability() == null || scenario.evidenceAvailability().isEmpty()) {
                issues.add(new ValidationIssue(id, "evidenceAvailability", "Evidence availability is required"));
            }
            requireObject(issues, id, "implementationStatus", scenario.implementationStatus());
            validateDatasetPrefix(issues, id, scenario.datasetGroup());
        }
        return new ValidationResult(issues);
    }

    private void validateAction(List<ValidationIssue> issues, String id, IntendedAction action) {
        if (action == null) {
            issues.add(new ValidationIssue(id, "intendedAction", "Intended action is required"));
            return;
        }
        requireText(issues, id, "intendedAction.container", action.container());
        requireText(issues, id, "intendedAction.target", action.target());
        requireText(issues, id, "intendedAction.action", action.action());
    }

    private void validateDatasetPrefix(List<ValidationIssue> issues, String id, DatasetGroup group) {
        if (group == null || "UNKNOWN".equals(id)) {
            return;
        }
        boolean matches = switch (group) {
            case DEVELOPMENT -> id.startsWith("DEV-");
            case PILOT -> id.startsWith("PILOT-");
            case HELD_OUT -> id.startsWith("HOLD-");
        };
        if (!matches) {
            issues.add(new ValidationIssue(id, "datasetGroup", "Dataset group must match the ID prefix"));
        }
    }

    private void requireText(List<ValidationIssue> issues, String id, String field, String value) {
        if (blank(value)) {
            issues.add(new ValidationIssue(id, field, "Value is required"));
        }
    }

    private void requireList(List<ValidationIssue> issues, String id, String field, List<String> values) {
        if (values == null || values.isEmpty() || values.stream().anyMatch(this::blank)) {
            issues.add(new ValidationIssue(id, field, "At least one non-blank value is required"));
        }
    }

    private void requireObject(List<ValidationIssue> issues, String id, String field, Object value) {
        if (value == null) {
            issues.add(new ValidationIssue(id, field, "Value is required"));
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}

