package com.raheel.agenticqa.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Loads the untracked AI configuration when an approved AI client actually needs it. */
public final class AiConfigurationLoader {

    /**
     * Reads and validates one explicit local file. Callers provide the path so later execution
     * commands can keep ownership of their working-directory and deployment conventions.
     */
    public AiConfiguration load(Path configurationPath) {
        if (configurationPath == null || !Files.isRegularFile(configurationPath)) {
            throw new IllegalStateException("AI configuration file was not found: " + configurationPath);
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configurationPath)) {
            properties.load(reader);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read AI configuration: " + configurationPath, exception);
        }

        return new AiConfiguration(
                parseBoolean(properties, "ai.enabled"),
                require(properties, "ai.provider"),
                require(properties, "ai.model"),
                require(properties, "ai.reasoningEffort"),
                require(properties, "ai.apiKey"));
    }

    private boolean parseBoolean(Properties properties, String key) {
        String value = require(properties, key);
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException(key + " must be true or false");
        }
        return Boolean.parseBoolean(value);
    }

    private String require(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return value.trim();
    }
}
