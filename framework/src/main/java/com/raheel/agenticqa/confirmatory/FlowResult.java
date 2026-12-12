package com.raheel.agenticqa.confirmatory;

/**
 * Outcome of running the scenario's test steps up to and including the step that exercises the fault.
 *
 * @param failedStep human-readable name of the step that failed; agent-visible, so it must describe the
 *                   test intent ("search for Apple") and never the injected fault
 * @param message    first line of the failure message, sanitised before it reaches the agent
 */
public record FlowResult(boolean failed, RiskDerivation.FailureKind failureKind, String failedStep, String message) {
    public static FlowResult passed(String step) {
        return new FlowResult(false, RiskDerivation.FailureKind.OTHER, step, "");
    }

    public static FlowResult failed(RiskDerivation.FailureKind kind, String step, String message) {
        return new FlowResult(true, kind, step, message == null ? "" : message);
    }

    /** Classifies a Selenium or driver exception by class name only, never by looking at the fault. */
    public static RiskDerivation.FailureKind classify(Throwable failure) {
        String name = failure.getClass().getSimpleName();
        if (name.contains("NoSuchElement") || name.contains("StaleElement") || name.contains("ElementNotInteractable")) {
            return RiskDerivation.FailureKind.NO_SUCH_ELEMENT;
        }
        if (name.contains("Timeout")) return RiskDerivation.FailureKind.TIMEOUT;
        if (name.contains("WebDriver") && String.valueOf(failure.getMessage()).contains("ERR_CONNECTION")) {
            return RiskDerivation.FailureKind.CONNECTION_ERROR;
        }
        if (name.contains("AssertionError") || name.contains("Assertion")) return RiskDerivation.FailureKind.ASSERTION_MISMATCH;
        return RiskDerivation.FailureKind.OTHER;
    }
}
