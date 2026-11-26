package com.raheel.agenticqa.config;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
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
                require(properties, "ai.apiKey"),
                parseNonNegative(properties, "ai.requestTimeoutSeconds"),
                parseNonNegative(properties, "ai.diagnosisDeadlineSeconds"),
                parseNonNegative(properties, "ai.maxTechnicalRetries"),
                parsePositive(properties, "ai.maxResponseBytes"),
                parseMoney(properties, "ai.fundingLimitUsd"),
                Path.of(require(properties, "ai.usageLogPath")));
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

    private int parseNonNegative(Properties properties, String key) {
        int value = parseInt(properties, key);
        if (value < 0) {
            throw new IllegalArgumentException(key + " must be zero or positive");
        }
        return value;
    }

    private int parsePositive(Properties properties, String key) {
        int value = parseInt(properties, key);
        if (value <= 0) {
            throw new IllegalArgumentException(key + " must be positive");
        }
        return value;
    }

    private int parseInt(Properties properties, String key) {
        try {
            return Integer.parseInt(require(properties, key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be an integer", exception);
        }
    }

    private BigDecimal parseMoney(Properties properties, String key) {
        try {
            return new BigDecimal(require(properties, key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be a decimal amount", exception);
        }
    }
}
