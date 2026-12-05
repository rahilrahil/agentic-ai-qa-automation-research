package com.raheel.agenticqa.agent;

/** Versioned instructions sent to the diagnosis model; changing them requires a new version. */
public final class DiagnosisPrompt {
    public static final String VERSION = "diagnosis-v1";
    public static final String SYSTEM = "Classify the failure using only the supplied permitted evidence. "
            + "Return only one JSON object, with no markdown or prose, using exactly these fields: "
            + "primaryCause (one of LOCATOR_DRIFT, TIMING, ENVIRONMENT_FAILURE, GENUINE_REGRESSION), "
            + "alternatives (array of zero to two of those values), confidencePercent (integer 0-100), "
            + "and evidenceReason (short string). Example: {\"primaryCause\":\"TIMING\",\"alternatives\":[],"
            + "\"confidencePercent\":80,\"evidenceReason\":\"readiness evidence\"}. "
            + "Do not recommend or execute recovery.";

    private DiagnosisPrompt() {
    }
}
