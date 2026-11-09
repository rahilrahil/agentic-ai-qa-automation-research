package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;

/** Contract only; scenario-specific fixed checks will be implemented after approval. */
public interface OutcomeOracle {
    OracleResult verify(ScenarioDefinition scenario);
}

