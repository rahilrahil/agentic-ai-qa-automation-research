package com.raheel.agenticqa.core.context;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;

import java.util.Objects;
import java.util.Optional;

/** Mutable state is scoped to one Cucumber scenario and is never stored globally. */
public final class ScenarioContext {
    private ApplicationUnderTest application;

    public void selectApplication(ApplicationUnderTest value) {
        this.application = Objects.requireNonNull(value, "application is required");
    }

    public ApplicationUnderTest application() {
        return Optional.ofNullable(application)
                .orElseThrow(() -> new IllegalStateException("No application selected for this scenario"));
    }

    public void clear() {
        application = null;
    }
}

