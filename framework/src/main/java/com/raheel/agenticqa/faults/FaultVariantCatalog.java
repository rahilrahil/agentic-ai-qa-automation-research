package com.raheel.agenticqa.faults;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Loads the committed fault catalogue without exposing ground truth to agent evidence. */
public final class FaultVariantCatalog {
    private final ObjectMapper mapper = new ObjectMapper(new YAMLFactory());

    public List<FaultVariantDefinition> loadClasspath(String resource) {
        try (InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource)) {
            if (input == null) throw new IllegalArgumentException("Fault catalogue not found: " + resource);
            FaultVariantDocument document = mapper.readValue(input, FaultVariantDocument.class);
            return List.copyOf(document.variants());
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to read fault catalogue: " + resource, exception);
        }
    }

    private record FaultVariantDocument(List<FaultVariantDefinition> variants) {
    }
}
