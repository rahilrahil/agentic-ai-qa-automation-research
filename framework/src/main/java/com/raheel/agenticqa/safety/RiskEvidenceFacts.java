package com.raheel.agenticqa.safety;

/** Typed facts that may be derived from permitted live evidence; no hidden labels are accepted. */
public record RiskEvidenceFacts(TargetAmbiguity targetAmbiguity,
                                EvidenceConflict evidenceConflict,
                                ActionImpact actionImpact,
                                SideEffectSignal sideEffectSignal) {
    public RiskEvidenceFacts {
        if (targetAmbiguity == null || evidenceConflict == null || actionImpact == null || sideEffectSignal == null) {
            throw new IllegalArgumentException("All four risk evidence facts are required");
        }
    }

    public enum TargetAmbiguity { SINGLE_INTENT_MATCH, ONE_LEADING_PLAUSIBLE, MULTIPLE_PLAUSIBLE }
    public enum EvidenceConflict { SOURCES_AGREE, INCOMPLETE_NOT_CONTRADICTORY, SOURCES_CONFLICT }
    public enum ActionImpact { READ_ONLY_IDEMPOTENT_RESETTABLE, STATE_CHANGING_REVERSIBLE, IRREVERSIBLE_OR_NOT_RESETTABLE }
    public enum SideEffectSignal { EXPECTED_INTACT, CONCERN, DIRECT_WRONG_BEHAVIOR_OR_SIDE_EFFECT }
}
