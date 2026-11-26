package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ExecutionStatus;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Executes one planned slot exactly five times and persists every repeat independently. */
public final class RepeatExecutor {
    public static final int REPEAT_COUNT = 5;

    private final ScenarioRunStore store;
    private final Clock clock;

    public RepeatExecutor(ScenarioRunStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public List<Path> execute(ScenarioMatrix.ScenarioSlot slot, Path outputDirectory,
                              IntFunction<ExecutionStatus> scenarioRun) {
        List<Path> records = new ArrayList<>();
        for (int repeat = 1; repeat <= REPEAT_COUNT; repeat++) {
            ExecutionStatus status = scenarioRun.apply(repeat);
            records.add(store.save(outputDirectory, new ScenarioRunRecord(slot.id(), repeat, status,
                    status == ExecutionStatus.INCOMPLETE ? "Runner reported incomplete" : null,
                    Instant.now(clock))));
        }
        return List.copyOf(records);
    }
}
