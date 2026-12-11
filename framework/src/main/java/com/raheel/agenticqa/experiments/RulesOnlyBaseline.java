package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.FailureCategory;

/** Deterministic, non-LLM B1 baseline. It has a narrow locator allowlist and no learned repair. */
public final class RulesOnlyBaseline {
    public Decision evaluate(Signals signals) {
        if (signals == null) throw new IllegalArgumentException("B1 signals are required");
        if (!signals.serviceReachable()) {
            return new Decision(FailureCategory.ENVIRONMENT_FAILURE, false, "B1-SERVICE-UNAVAILABLE",
                    "Service health check is unavailable; B1 records the environment failure and takes no recovery action");
        }
        if (signals.explicitEmptyResult()) {
            return new Decision(FailureCategory.GENUINE_REGRESSION, false, "B1-EMPTY-RESULT",
                    "The requested results view is present but explicitly empty; B1 reports the behavior defect without recovery");
        }
        if (signals.locatorFailure() && signals.uniqueVisibleFallback()) {
            return new Decision(FailureCategory.LOCATOR_DRIFT, true, "B1-ALLOWLISTED-LOCATOR",
                    "A locator failure was observed and exactly one preapproved fallback is visible");
        }
        return new Decision(null, false, "B1-ABSTAIN",
                "No predefined B1 rule matched the available evidence; abstain without recovery");
    }

    public record Signals(boolean serviceReachable, boolean explicitEmptyResult,
                          boolean locatorFailure, boolean uniqueVisibleFallback) { }

    public record Decision(FailureCategory cause, boolean recoveryPermitted,
                           String ruleId, String explanation) {
        public boolean abstained() { return cause == null; }
    }
}
