package com.raheel.agenticqa.scenarios.registry;

import java.util.List;

/** Immutable validation output; callers must explicitly check validity before execution. */
public record ValidationResult(List<ValidationIssue> issues) {
    public ValidationResult {
        issues = List.copyOf(issues);
    }

    public boolean isValid() {
        return issues.isEmpty();
    }

    public void throwIfInvalid() {
        if (!isValid()) {
            throw new IllegalArgumentException("Scenario register is invalid: " + issues);
        }
    }
}

