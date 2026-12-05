package com.raheel.agenticqa.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Appends redacted usage records without exposing prompts, responses or credentials. */
public final class AiUsageLedger {
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public void append(Path path, AiUsageRecord record) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, mapper.writeValueAsString(record) + System.lineSeparator(),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write the AI usage record", exception);
        }
    }

    /** Reads only the newest redacted usage record for the immediately preceding call. */
    public Optional<AiUsageRecord> latest(Path path) {
        if (path == null || !Files.isRegularFile(path)) return Optional.empty();
        try {
            String last = Files.readAllLines(path).stream()
                    .filter(line -> !line.isBlank())
                    .reduce((first, second) -> second)
                    .orElse("");
            return last.isBlank() ? Optional.empty() : Optional.of(mapper.readValue(last, AiUsageRecord.class));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }
}
