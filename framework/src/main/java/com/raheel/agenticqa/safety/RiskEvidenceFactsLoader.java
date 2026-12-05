package com.raheel.agenticqa.safety;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.EnumMap;
import java.util.Map;

/** Loads explicitly recorded, permitted-evidence facts; missing facts fail closed. */
public final class RiskEvidenceFactsLoader {
    public RiskEvidenceFacts load(Path path) {
        if (path == null || !Files.isRegularFile(path)) return null;
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(path)) { p.load(input); }
        catch (IOException exception) { return null; }
        try {
            return new RiskEvidenceFacts(
                    RiskEvidenceFacts.TargetAmbiguity.valueOf(required(p, "targetAmbiguity")),
                    RiskEvidenceFacts.EvidenceConflict.valueOf(required(p, "evidenceConflict")),
                    RiskEvidenceFacts.ActionImpact.valueOf(required(p, "actionImpact")),
                    RiskEvidenceFacts.SideEffectSignal.valueOf(required(p, "sideEffectSignal")));
        } catch (IllegalArgumentException exception) { return null; }
    }

    public Map<RiskFactor, String> loadSources(Path path) {
        EnumMap<RiskFactor, String> sources = new EnumMap<>(RiskFactor.class);
        if (path == null || !Files.isRegularFile(path)) return sources;
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(path)) { p.load(input); }
        catch (IOException exception) { return sources; }
        for (RiskFactor factor : RiskFactor.values()) {
            String source = p.getProperty("risk.fact.source." + factor.name());
            if (source != null && !source.isBlank()) sources.put(factor, source.trim());
        }
        return sources;
    }

    private String required(Properties p, String key) {
        String value = p.getProperty("risk.fact." + key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + key);
        return value.trim();
    }
}
