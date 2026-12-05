package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;

/** Scenario execution contract; comparison-arm validation is provided by ComparisonOrchestrator. */
public interface ExperimentRunner {
    void run(ScenarioDefinition scenario);
}

