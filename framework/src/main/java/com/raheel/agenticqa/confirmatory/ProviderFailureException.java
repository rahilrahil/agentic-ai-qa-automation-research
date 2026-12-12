package com.raheel.agenticqa.confirmatory;

/**
 * The AI provider could not be reached or refused the call after bounded retries.
 *
 * <p>This is a harness failure, not a model behaviour: the run becomes EXECUTION_ERROR and is counted
 * toward the study halt rule. It must never be recorded as a diagnosis, an abstention or a PASS.
 */
public final class ProviderFailureException extends RuntimeException {
    private final boolean fatal;

    /** @param fatal true for failures that cannot clear by retrying (exhausted credit, invalid key) */
    public ProviderFailureException(String code, boolean fatal) {
        super(code);
        this.fatal = fatal;
    }

    public boolean fatal() {
        return fatal;
    }
}
