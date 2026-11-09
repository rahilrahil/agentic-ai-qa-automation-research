package com.raheel.agenticqa.safety;

import com.raheel.agenticqa.agent.DiagnosisResult;
import com.raheel.agenticqa.evidence.EvidencePackage;

/** Contract only; risk scoring and confidence thresholds belong to later approved cards. */
public interface SafetyGate {
    SafetyDecision decide(DiagnosisResult diagnosis, EvidencePackage evidence);
}

