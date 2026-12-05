package com.raheel.agenticqa.experiments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Creates an isolated append-only directory for one comparison measurement phase. */
public final class MeasurementRunBoundary {
    private MeasurementRunBoundary() { }

    public static Path prepare(Path output) {
        if (output == null) throw new IllegalArgumentException("measurement output is required");
        try {
            if (Files.exists(output)) {
                try (var entries = Files.list(output)) {
                    if (entries.findAny().isPresent()) {
                        throw new IllegalStateException("Measurement output directory must be new or empty: " + output);
                    }
                }
            } else {
                Files.createDirectories(output);
            }
            Files.createDirectories(output.resolve("full"));
            Files.createDirectories(output.resolve("cucumber"));
            Files.createDirectories(output.resolve("evidence"));
            return output.toAbsolutePath().normalize();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to prepare measurement output: " + output, exception);
        }
    }
}
