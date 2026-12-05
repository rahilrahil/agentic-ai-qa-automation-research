package com.raheel.agenticqa.safety;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Properties;

/** Validates one run's risk-facts file against its own permitted evidence directory. */
public final class RiskFactsValidator {
    public Result validate(Path factsPath, Path evidenceDirectory) {
        if (factsPath == null || evidenceDirectory == null || !Files.isRegularFile(factsPath)
                || !Files.isDirectory(evidenceDirectory)) return Result.invalid("facts or evidence directory unavailable");
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(factsPath)) { p.load(input); }
        catch (IOException exception) { return Result.invalid("facts file unreadable"); }
        Path evidenceRoot = evidenceDirectory.toAbsolutePath().normalize();
        EnumMap<RiskFactor, String> sources = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) {
            // Review files use risk.fact.source.*; bound runtime files use
            // risk.<FACTOR>.source. Both formats are validated against the
            // current run directory and remain fail-closed.
            String value = p.getProperty("risk.fact.source." + factor.name());
            if (value == null || value.isBlank()) value = p.getProperty("risk." + factor.name() + ".source");
            if (value == null || value.isBlank()) return Result.invalid("missing source path for " + factor);
            if (value.toLowerCase().contains("oracle") || value.toLowerCase().contains("ground_truth")
                    || value.toLowerCase().contains("fault-id")) {
                return Result.invalid("hidden source is not permitted for " + factor);
            }
            Path source = evidenceRoot.resolve(value).normalize();
            if (!source.startsWith(evidenceRoot)
                    || !Files.isRegularFile(source)) {
                return Result.invalid("source path is outside or missing for " + factor);
            }
            sources.put(factor, value);
        }
        return new Result(true, "All four risk facts reference permitted per-run evidence");
    }

    public record Result(boolean valid, String explanation) {
        static Result invalid(String explanation) { return new Result(false, explanation); }
    }
}
