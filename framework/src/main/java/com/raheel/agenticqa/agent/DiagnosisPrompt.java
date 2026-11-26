package com.raheel.agenticqa.agent;

/** Versioned instructions sent to the diagnosis model; changing them requires a new version. */
public final class DiagnosisPrompt {
    public static final String VERSION = "diagnosis-v1";
    public static final String SYSTEM = "Classify the failure using only the supplied permitted evidence. "
            + "Return JSON with primaryCause, alternatives (maximum two), confidencePercent and evidenceReason. "
            + "Do not recommend or execute recovery.";

    private DiagnosisPrompt() {
    }
}
