package com.raheel.agenticqa.recovery;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecoveryActionRegistryTest {
    @Test
    void refusesUnregisteredScenarioInsteadOfInventingRecovery() {
        var registry = new RecoveryActionRegistry(Map.of());
        assertThatThrownBy(() -> registry.actionFor("PILOT-MISSING-001"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No recovery callback registered");
    }
}
