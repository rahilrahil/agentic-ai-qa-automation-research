package com.raheel.agenticqa.core.model;

/** Tracks scenario readiness without treating a draft as an executable research case. */
public enum ImplementationStatus {
    DRAFT,
    READY_FOR_PILOT,
    FROZEN,
    RETIRED
}

