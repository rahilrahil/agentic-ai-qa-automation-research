package com.raheel.agenticqa.experiments;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists one complete pilot-phase record. When a file already exists for the same
 * scenario/repeat, it is overwritten: the checkpoint mechanism guarantees we only run
 * entries that were not successfully completed, so an existing file without a checkpoint
 * entry is from a previously failed run and should be replaced.
 */
public final class PilotExecutionRecordStore {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public Path save(Path directory, PilotExecutionRecord record) {
        try {
            Files.createDirectories(directory);
            Path file = directory.resolve(record.scenarioId() + "-repeat-" + record.repeatNumber() + "-full.json");
            mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), record);
            return file;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save complete pilot execution record", exception);
        }
    }
}
