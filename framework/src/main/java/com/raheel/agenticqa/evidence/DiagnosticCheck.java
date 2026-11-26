package com.raheel.agenticqa.evidence;

/** The only additional checks the diagnosis agent may request after the initial failure. */
public enum DiagnosticCheck {
    DOM_ACCESSIBILITY,
    SCREENSHOT,
    CONSOLE_ERROR_LOG,
    NETWORK_SERVICE_HEALTH,
    PREVIOUS_RUN_HISTORY
}
