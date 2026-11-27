package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.ExecutionStatus;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

/** Executes only explicitly supplied pilot slots and preserves every repeat result. */
public final class PilotExecutionCoordinator {
    private final RepeatExecutor repeats;

    public PilotExecutionCoordinator(ScenarioRunStore store, Clock clock) {
        this.repeats = new RepeatExecutor(Objects.requireNonNull(store, "store is required"),
                Objects.requireNonNull(clock, "clock is required"));
    }

    public PilotRun execute(List<ScenarioMatrix.ScenarioSlot> slots, Path outputDirectory,
                            PilotCaseExecutor executor) {
        Objects.requireNonNull(slots, "slots is required");
        Objects.requireNonNull(outputDirectory, "outputDirectory is required");
        Objects.requireNonNull(executor, "executor is required");
        if (slots.isEmpty()) throw new IllegalArgumentException("At least one pilot slot is required");
        if (slots.stream().anyMatch(slot -> slot == null || slot.datasetGroup() != DatasetGroup.PILOT)) {
            throw new IllegalArgumentException("Pilot coordinator accepts pilot slots only");
        }
        int[] incomplete = {0};
        int records = 0;
        for (ScenarioMatrix.ScenarioSlot slot : slots) {
            var paths = repeats.execute(slot, outputDirectory, repeat -> {
                ExecutionStatus status = executor.run(slot, repeat);
                if (status == ExecutionStatus.INCOMPLETE) incomplete[0]++;
                return status;
            });
            records += paths.size();
        }
        return new PilotRun(slots.size(), records, incomplete[0],
                "Pilot records are development evidence; held-out membership is not accepted");
    }

    @FunctionalInterface
    public interface PilotCaseExecutor {
        ExecutionStatus run(ScenarioMatrix.ScenarioSlot slot, int repeat);

    }

    public record PilotRun(int slotCount, int persistedRepeatCount, int incompleteRuns, String note) {
    }
}
