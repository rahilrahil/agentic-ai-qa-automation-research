package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.core.model.ImplementationStatus;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class IndependentOracleRegistryTest {
    @Test
    void unknownIsNotConvertedToPass() {
        var scenario = new ScenarioDefinition("DEV-ORACLE-001", ApplicationUnderTest.ORANGE_HRM,
                DatasetGroup.DEVELOPMENT, FailureCategory.LOCATOR_DRIFT, "Oracle test",
                List.of("baseline"), new IntendedAction("page", "target", "observe"), "expected",
                "fixed check", List.of("reset"), Map.of("dom", true), true, ImplementationStatus.DRAFT);
        var result = new IndependentOracleRegistry(Map.of()).verify(scenario);
        assertThat(result.outcome()).isEqualTo(OracleOutcome.UNKNOWN);
    }
}
