package com.raheel.agenticqa.safety;

/** Evidence sources permitted for risk scoring; hidden oracle/ground truth is excluded. */
public enum PermittedRiskEvidenceSource {
    STEP_EXCEPTION,
    BROWSER_ERROR,
    DOM_SNAPSHOT,
    SCREENSHOT_CAPTURED,
    BROWSER_STATUS,
    SERVICE_HEALTH,
    PREVIOUS_RUN_HISTORY,
    RISK_FACTOR_EVIDENCE
}
