package com.raheel.agenticqa.safety;

/** Result contract for a future gate; this batch does not implement scoring or thresholds. */
public record SafetyDecision(boolean recoveryPermitted, String reasonCode, String explanation) {
}

