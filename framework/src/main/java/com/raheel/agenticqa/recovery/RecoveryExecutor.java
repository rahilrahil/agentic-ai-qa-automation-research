package com.raheel.agenticqa.recovery;

import com.raheel.agenticqa.safety.SafetyDecision;

/** Contract only; execution is intentionally impossible until the safety mechanism is approved. */
public interface RecoveryExecutor {
    void execute(RecoveryRequest request, SafetyDecision decision);
}

