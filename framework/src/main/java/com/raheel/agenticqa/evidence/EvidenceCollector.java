package com.raheel.agenticqa.evidence;

import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;

/** Contract only; collection rules will be implemented after the evidence list is confirmed. */
public interface EvidenceCollector {
    EvidencePackage collect(ScenarioDefinition scenario, Throwable failure);
}

