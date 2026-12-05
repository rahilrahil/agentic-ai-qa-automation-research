package com.raheel.agenticqa.experiments;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Persists one complete pilot-phase record without overwriting another repeat. */
public final class PilotExecutionRecordStore {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public Path save(Path directory, PilotExecutionRecord record) {
        try {
            Files.createDirectories(directory);
            Path file = directory.resolve(record.scenarioId() + "-repeat-" + record.repeatNumber() + "-full.json");
            if (Files.exists(file)) throw new IllegalStateException("Pilot execution record already exists: " + file);
            mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), record);
            return file;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save complete pilot execution record", exception);
        }
    }
}
