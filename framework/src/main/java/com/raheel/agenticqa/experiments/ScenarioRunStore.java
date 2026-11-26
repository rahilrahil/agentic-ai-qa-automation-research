package com.raheel.agenticqa.experiments;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Stores each repeat under a unique path and refuses to overwrite an existing run. */
public final class ScenarioRunStore {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public Path save(Path directory, ScenarioRunRecord record) {
        try {
            Files.createDirectories(directory);
            Path output = directory.resolve(record.scenarioId() + "-repeat-" + record.repeatNumber() + ".json");
            if (Files.exists(output)) {
                throw new IllegalStateException("Run record already exists: " + output);
            }
            mapper.writeValue(output.toFile(), record);
            return output;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save run record", exception);
        }
    }
}
