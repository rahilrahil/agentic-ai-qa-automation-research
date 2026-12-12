package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;
import java.util.Objects;

/**
 * The single AI diagnosis stored for one scenario run. Every condition and confidence threshold is
 * evaluated offline from this exact object, so threshold comparisons never involve a second
 * stochastic model call.
 *
 * @param proposedActionId id from the candidate menu shown to the model, or {@link #NO_ACTION}
 * @param rawOutput        exact text returned by the model, kept for audit and replay
 */
public record StoredDiagnosis(FailureCategory primaryCause,
                              List<FailureCategory> alternatives,
                              int confidencePercent,
                              String proposedActionId,
                              String evidenceReason,
                              String rawOutput,
                              String promptSha256,
                              String model,
                              long inputTokens,
                              long outputTokens) {
    public static final String NO_ACTION = "NONE";

    public StoredDiagnosis {
        Objects.requireNonNull(primaryCause, "primaryCause is required");
        alternatives = List.copyOf(alternatives);
        if (confidencePercent < 0 || confidencePercent > 100) {
            throw new IllegalArgumentException("confidencePercent must be between 0 and 100");
        }
        Objects.requireNonNull(proposedActionId, "proposedActionId is required");
    }

    public boolean proposesAction() {
        return !NO_ACTION.equals(proposedActionId);
    }
}
