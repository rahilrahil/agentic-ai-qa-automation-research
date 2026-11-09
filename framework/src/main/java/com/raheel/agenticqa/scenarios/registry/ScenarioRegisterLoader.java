package com.raheel.agenticqa.scenarios.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;

import java.io.IOException;
import java.io.InputStream;

/** Loads scenario metadata without exposing it to agent-visible evidence. */
public final class ScenarioRegisterLoader {
    private final ObjectMapper mapper = new ObjectMapper(new YAMLFactory()).registerModule(new Jdk8Module());

    public ScenarioRegister loadClasspath(String resource) {
        try (InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalArgumentException("Scenario register not found: " + resource);
            }
            return mapper.readValue(input, ScenarioRegister.class);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to read scenario register: " + resource, exception);
        }
    }
}

