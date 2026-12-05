package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.evidence.EvidencePackage;

/** Bounded diagnosis contract; abstention is an explicit, first-class outcome. */
public interface FailureDiagnosisAgent {
    DiagnosisOutcome diagnose(EvidencePackage evidence);
}

