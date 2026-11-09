package com.raheel.agenticqa.config;

import java.util.Map;

/** Resolves credentials by variable name so no secret value enters source configuration. */
public final class CredentialsProvider {
    private final Map<String, String> environment;

    public CredentialsProvider() {
        this(System.getenv());
    }

    CredentialsProvider(Map<String, String> environment) {
        this.environment = Map.copyOf(environment);
    }

    public Credentials load(FrameworkConfig.ApplicationConfig application) {
        return new Credentials(
                require(application.usernameEnvironmentVariable()),
                require(application.passwordEnvironmentVariable()));
    }

    private String require(String variable) {
        String value = environment.get(variable);
        if (value == null || value.isBlank()) {
            // Report only the missing variable name; never include a credential value in errors.
            throw new IllegalStateException("Required credential environment variable is missing: " + variable);
        }
        return value;
    }
}
