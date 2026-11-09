package com.raheel.agenticqa.agent;

import com.raheel.agenticqa.evidence.EvidencePackage;

/** Contract only; provider/model settings remain unimplemented until supervisor confirmation. */
public interface FailureDiagnosisAgent {
    DiagnosisResult diagnose(EvidencePackage evidence);
}

