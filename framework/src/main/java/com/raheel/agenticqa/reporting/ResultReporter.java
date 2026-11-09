package com.raheel.agenticqa.reporting;

import com.raheel.agenticqa.core.model.ExecutionStatus;

/** Minimal reporting boundary; metric calculations are intentionally deferred. */
public interface ResultReporter {
    void record(String scenarioId, ExecutionStatus status, String detail);
}

