package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.List;

/** Structured agent output that can be scored without manually interpreting prose. */
public record DiagnosisResult(
        FailureCategory primaryCause,
        List<FailureCategory> alternatives,
        int confidencePercent,
        String evidenceReason
) {
    public DiagnosisResult {
        alternatives = List.copyOf(alternatives);
        if (alternatives.size() > 2) {
            throw new IllegalArgumentException("A diagnosis may contain at most two alternatives");
        }
        if (confidencePercent < 0 || confidencePercent > 100) {
            throw new IllegalArgumentException("confidencePercent must be between 0 and 100");
        }
        if (evidenceReason == null || evidenceReason.isBlank()) {
            throw new IllegalArgumentException("evidenceReason is required");
        }
    }
}

