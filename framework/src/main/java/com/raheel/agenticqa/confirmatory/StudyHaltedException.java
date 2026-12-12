package com.raheel.agenticqa.confirmatory;

/** Thrown when {@link HaltRule} stops the whole study; completed runs stay on disk and the study can be resumed. */
public final class StudyHaltedException extends RuntimeException {
    public StudyHaltedException(String reason) {
        super(reason);
    }
}
