package com.raheel.agenticqa.core.model;

/** Primary labels defined by the approved proposal. Mixed cases are reported separately. */
public enum FailureCategory {
    LOCATOR_DRIFT,
    TIMING,
    ENVIRONMENT_FAILURE,
    GENUINE_REGRESSION,
    MIXED_OR_UNCLEAR
}

