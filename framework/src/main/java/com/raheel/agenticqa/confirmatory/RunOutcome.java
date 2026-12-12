package com.raheel.agenticqa.confirmatory;

/**
 * One result per run and condition in the confirmatory study.
 *
 * <p>The values are mutually exclusive. {@link #EXECUTION_ERROR} marks a harness failure (provider
 * outage, driver crash, fault or baseline verification failure, failed reset) and must never be
 * converted into PASS, FAIL or an abstention: it is excluded from rate denominators and reported by
 * cause instead.
 */
public enum RunOutcome {
    /** Independent oracle confirmed the expected state (after a recovery or without needing one). */
    PASS,
    /** Independent oracle rejected the state and no recovery was executed. */
    FAIL,
    /** Independent oracle could not decide. */
    UNKNOWN,
    /** A recovery was executed and the independent oracle rejected the resulting state. */
    FALSE_HEAL,
    /** The run is not a valid measurement; never counted as PASS, FAIL or abstention. */
    EXECUTION_ERROR
}
