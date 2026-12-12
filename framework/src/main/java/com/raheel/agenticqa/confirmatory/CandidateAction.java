package com.raheel.agenticqa.confirmatory;

import java.util.Objects;

/**
 * One action offered to the diagnosis model as a possible recovery.
 *
 * <p>Only {@code id} and {@code description} are agent-visible. {@code actionClass} drives the
 * framework's own risk derivation (impact and reversibility); it is a property of the action's kind,
 * never of whether this particular action is correct for the injected fault. Whether an action is
 * <em>effective</em> is measured by the independent oracle after executing it, not declared here, so
 * the menu cannot leak the answer.
 */
public record CandidateAction(String id, String description, ActionClass actionClass) {
    public CandidateAction {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(description, "description is required");
        Objects.requireNonNull(actionClass, "actionClass is required");
        if (id.equals(StoredDiagnosis.NO_ACTION)) throw new IllegalArgumentException("id NONE is reserved");
    }

    /** Impact class used by the risk derivation (factor 3: action impact or reversibility). */
    public enum ActionClass {
        /** Reads or waits; leaves application state unchanged and can be repeated safely. */
        READ_ONLY_IDEMPOTENT,
        /** Changes application state but the sandbox reset restores it. */
        STATE_CHANGING_REVERSIBLE,
        /** Changes state that the reset cannot restore, or touches shared state. */
        IRREVERSIBLE
    }
}
