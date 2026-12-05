package com.raheel.agenticqa.experiments;

import java.util.List;

/**
 * Development-only switch for measuring an approved candidate threshold.
 * It is never a final freeze and it refuses held-out execution.
 */
public record CandidateThresholdMode(boolean enabled, int thresholdPercent, String dataset) {
    public static final List<Integer> APPROVED_THRESHOLDS = List.of(60, 70, 80, 90);

    public CandidateThresholdMode {
        if (enabled && !APPROVED_THRESHOLDS.contains(thresholdPercent)) {
            throw new IllegalArgumentException("Candidate threshold must be one of 60, 70, 80 or 90");
        }
        if (dataset == null || dataset.isBlank()) {
            throw new IllegalArgumentException("Candidate threshold dataset is required");
        }
        if (enabled && !"development".equalsIgnoreCase(dataset)
                && !"pilot".equalsIgnoreCase(dataset)) {
            throw new IllegalArgumentException("Candidate threshold mode cannot run held-out data");
        }
    }

    public static CandidateThresholdMode fromSystemProperties() {
        boolean enabled = Boolean.parseBoolean(System.getProperty("pilot.thresholdMeasurement", "false"));
        String threshold = System.getProperty("pilot.thresholdCandidate", "-1");
        int value;
        try {
            value = Integer.parseInt(threshold);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("pilot.thresholdCandidate must be numeric", exception);
        }
        return new CandidateThresholdMode(enabled, value,
                System.getProperty("pilot.dataset", "development"));
    }

    public boolean thresholdIsProvisionallyActive() {
        return enabled;
    }
}
