package com.raheel.agenticqa.core.model;

/** Explicit statuses prevent missing or uncheckable outcomes from being counted as passes. */
public enum ExecutionStatus {
    PASSED,
    FAILED,
    UNKNOWN,
    INCOMPLETE,
    ABSTAINED
}

