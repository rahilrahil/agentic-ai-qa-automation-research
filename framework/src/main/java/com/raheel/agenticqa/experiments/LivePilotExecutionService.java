package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ExecutionStatus;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Wires the repeat coordinator to the complete per-case phase pipeline without inventing phases. */
public final class LivePilotExecutionService {
    private final PilotExecutionCoordinator coordinator;
    private final PilotCasePipeline pipeline = new PilotCasePipeline();

    public LivePilotExecutionService(ScenarioRunStore store, Clock clock) {
        this.coordinator = new PilotExecutionCoordinator(Objects.requireNonNull(store), Objects.requireNonNull(clock));
    }

    public PilotExecutionCoordinator.PilotRun execute(
            List<ScenarioMatrix.ScenarioSlot> slots,
            Path outputDirectory,
            Function<ScenarioMatrix.ScenarioSlot, PilotCasePipeline.PhaseCallbacks> phases) {
        Objects.requireNonNull(phases, "phases is required");
        return coordinator.execute(slots, outputDirectory, (slot, repeat) -> {
            PilotCasePipeline.PilotCaseResult result = pipeline.execute(phases.apply(slot));
            return result.status();
        });
    }

    /**
     * Executes the same bounded pipeline while retaining every phase result.
     * This path is deliberately separate from the legacy status-only method so
     * existing development runners cannot silently lose their compatibility.
     */
    public PilotExecutionCoordinator.PilotRun executeDetailed(
            List<ScenarioMatrix.ScenarioSlot> slots,
            Path outputDirectory,
            Path detailedOutputDirectory,
            BiFunction<ScenarioMatrix.ScenarioSlot, Integer, PilotCasePipeline.PhaseCallbacks> phases) {
        Objects.requireNonNull(slots, "slots is required");
        Objects.requireNonNull(outputDirectory, "outputDirectory is required");
        Objects.requireNonNull(detailedOutputDirectory, "detailedOutputDirectory is required");
        Objects.requireNonNull(phases, "phases is required");
        if (slots.isEmpty()) throw new IllegalArgumentException("At least one pilot slot is required");
        if (slots.stream().anyMatch(slot -> slot == null || slot.datasetGroup() != com.raheel.agenticqa.core.model.DatasetGroup.PILOT)) {
            throw new IllegalArgumentException("Pilot coordinator accepts pilot slots only");
        }
        ScenarioRunStore basicStore = new ScenarioRunStore();
        PilotExecutionRecordStore detailedStore = new PilotExecutionRecordStore();
        int records = 0;
        int incomplete = 0;
        for (ScenarioMatrix.ScenarioSlot slot : slots) {
            for (int repeat = 1; repeat <= RepeatExecutor.REPEAT_COUNT; repeat++) {
                Instant started = Instant.now();
                PilotCasePipeline.PilotCaseResult result = pipeline.execute(phases.apply(slot, repeat));
                Instant completed = Instant.now();
                if (result.status() == ExecutionStatus.INCOMPLETE) incomplete++;
                basicStore.save(outputDirectory, new ScenarioRunRecord(slot.id(), repeat, result.status(),
                        result.status() == ExecutionStatus.INCOMPLETE ? result.explanation() : null, started));
                detailedStore.save(detailedOutputDirectory, PilotExecutionRecord.fromPipeline(slot.id(), repeat,
                        started, completed, null, result, PilotExecutionRecord.ApiUsageSnapshot.unavailable()));
                records++;
            }
        }
        return new PilotExecutionCoordinator.PilotRun(slots.size(), records, incomplete,
                "Detailed pilot records retain phase snapshots; held-out membership is not accepted");
    }
}
