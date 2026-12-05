package com.raheel.agenticqa.agent;

import java.util.Optional;

/** Explicit diagnosis result: either a parsed diagnosis or a recorded abstention reason. */
public record DiagnosisOutcome(Optional<DiagnosisResult> diagnosis, String abstentionReason) {
    public DiagnosisOutcome {
        diagnosis = diagnosis == null ? Optional.empty() : diagnosis;
        if (diagnosis.isEmpty() && (abstentionReason == null || abstentionReason.isBlank())) {
            throw new IllegalArgumentException("An abstention must include a reason");
        }
        if (diagnosis.isPresent() && abstentionReason != null && !abstentionReason.isBlank()) {
            throw new IllegalArgumentException("A diagnosis cannot also contain an abstention reason");
        }
    }

    public static DiagnosisOutcome diagnosed(DiagnosisResult result) {
        return new DiagnosisOutcome(Optional.of(result), "");
    }

    public static DiagnosisOutcome abstained(String reason) {
        return new DiagnosisOutcome(Optional.empty(), reason);
    }

    public boolean abstained() { return diagnosis.isEmpty(); }
}
