package com.raheel.agenticqa.recovery;

import java.time.Duration;

/** Describes one bounded recovery request without authorizing its execution. */
public record RecoveryRequest(String type, String target, String justification, Duration waitDuration) {
    public RecoveryRequest {
        if (type == null || type.isBlank() || target == null || target.isBlank()
                || justification == null || justification.isBlank()) {
            throw new IllegalArgumentException("Recovery type, target and justification are required");
        }
        if (waitDuration == null || waitDuration.isNegative()) throw new IllegalArgumentException("wait must be non-negative");
    }

    public RecoveryRequest(String type, String target, String justification) {
        this(type, target, justification, Duration.ZERO);
    }
}

