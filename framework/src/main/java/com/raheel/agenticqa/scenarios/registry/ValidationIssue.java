package com.raheel.agenticqa.scenarios.registry;

/** A machine-readable validation failure with enough context to correct the register. */
public record ValidationIssue(String scenarioId, String field, String message) {
}

