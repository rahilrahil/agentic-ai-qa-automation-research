package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.ExecutionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PilotExecutionCoordinatorTest {
    @TempDir Path output;

    @Test
    void runsOnlyExplicitPilotSlotsAndStoresFiveRepeats() {
        var slot = new ScenarioMatrix.ScenarioSlot("PILOT-ORANGE_HRM-TIMING-01",
                com.raheel.agenticqa.core.model.ApplicationUnderTest.ORANGE_HRM,
                DatasetGroup.PILOT, com.raheel.agenticqa.core.model.FailureCategory.TIMING, 1);
        var result = new PilotExecutionCoordinator(new ScenarioRunStore(),
                Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)).execute(List.of(slot), output,
                (candidate, repeat) -> ExecutionStatus.PASSED);
        assertThat(result.slotCount()).isEqualTo(1);
        assertThat(result.persistedRepeatCount()).isEqualTo(5);
    }

    @Test
    void rejectsDevelopmentOrHeldOutSlots() {
        var slot = ScenarioMatrix.create(DatasetGroup.DEVELOPMENT).get(0);
        assertThatThrownBy(() -> new PilotExecutionCoordinator(new ScenarioRunStore(), Clock.systemUTC())
                .execute(List.of(slot), output, (candidate, repeat) -> ExecutionStatus.PASSED))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
