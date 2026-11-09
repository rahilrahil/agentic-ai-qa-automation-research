package com.raheel.agenticqa.scenarios.registry;

import java.util.List;

/** YAML root object for a version-controlled scenario register. */
public record ScenarioRegister(List<ScenarioDefinition> scenarios) {
}

