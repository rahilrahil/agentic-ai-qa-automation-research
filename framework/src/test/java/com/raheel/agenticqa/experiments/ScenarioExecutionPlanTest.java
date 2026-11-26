package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.ExecutionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScenarioExecutionPlanTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsEightyIndependentSlotsForEachDatasetGroup() {
        assertThat(ScenarioMatrix.create(DatasetGroup.PILOT)).hasSize(80)
                .allMatch(slot -> slot.id().startsWith("PILOT-"));
        assertThat(ScenarioMatrix.create(DatasetGroup.HELD_OUT)).hasSize(80)
                .allMatch(slot -> slot.id().startsWith("HOLD-"));
    }

    @Test
    void storesFiveRepeatsWithoutOverwriting() {
        ScenarioRunStore store = new ScenarioRunStore();
        for (int repeat = 1; repeat <= 5; repeat++) {
            store.save(temporaryDirectory, new ScenarioRunRecord("PILOT-ORANGE_HRM-TIMING-01",
                    repeat, ExecutionStatus.PASSED, null, Instant.parse("2026-11-27T00:00:00Z")));
        }
        assertThat(temporaryDirectory.toFile().listFiles()).hasSize(5);
        assertThatThrownBy(() -> store.save(temporaryDirectory, new ScenarioRunRecord(
                "PILOT-ORANGE_HRM-TIMING-01", 1, ExecutionStatus.PASSED, null,
                Instant.parse("2026-11-27T00:00:00Z")))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void repeatExecutorRunsTheSameSlotFiveTimes() {
        ScenarioMatrix.ScenarioSlot slot = ScenarioMatrix.create(DatasetGroup.PILOT).get(0);
        int[] calls = {0};
        new RepeatExecutor(new ScenarioRunStore(), Clock.fixed(Instant.parse("2026-11-27T00:00:00Z"),
                java.time.ZoneOffset.UTC)).execute(slot, temporaryDirectory, repeat -> {
            calls[0]++;
            return ExecutionStatus.PASSED;
        });

        assertThat(calls[0]).isEqualTo(RepeatExecutor.REPEAT_COUNT);
        assertThat(temporaryDirectory.toFile().listFiles()).hasSize(RepeatExecutor.REPEAT_COUNT);
    }

    @Test
    void rejectsInvalidSplitAndFreezesValidMembership() {
        var slots = ScenarioMatrix.create(DatasetGroup.PILOT);
        assertThat(new DatasetSplitValidator().validate(slots).valid()).isTrue();
        var frozen = DatasetMembershipFreeze.freeze(slots);
        frozen.verify(slots);

        var invalid = new ScenarioMatrix.ScenarioSlot("HOLD-ORANGE_HRM-TIMING-01",
                slots.get(0).application(), DatasetGroup.PILOT, slots.get(0).failureCategory(), 1);
        assertThat(new DatasetSplitValidator().validate(java.util.List.of(invalid)).valid()).isFalse();
        assertThatThrownBy(() -> frozen.verify(java.util.List.of(invalid)))
                .isInstanceOf(IllegalStateException.class);
    }
}
