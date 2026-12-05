package com.raheel.agenticqa.safety;

import com.raheel.agenticqa.evidence.ScenarioEvidenceRecorder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Emits explicit, source-backed factor evidence into the current run without hidden labels. */
public final class RiskEvidenceEmitter {
    public Map<RiskFactor, FactorEvidence> load(Path propertiesPath) {
        EnumMap<RiskFactor, FactorEvidence> result = new EnumMap<>(RiskFactor.class);
        if (propertiesPath == null || !Files.isRegularFile(propertiesPath)) return result;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(propertiesPath)) {
            properties.load(input);
        } catch (IOException exception) {
            return result;
        }
        for (RiskFactor factor : RiskFactor.values()) {
            String prefix = "risk." + factor.name() + ".";
            String scoreText = properties.getProperty(prefix + "score");
            String source = properties.getProperty(prefix + "source");
            String statement = properties.getProperty(prefix + "evidence");
            if (scoreText == null || source == null || source.isBlank()
                    || statement == null || statement.isBlank()) continue;
            try {
                result.put(factor, new FactorEvidence(Integer.parseInt(scoreText.trim()), source.trim(), statement.trim()));
            } catch (NumberFormatException ignored) {
                // Invalid input remains absent and the downstream rubric fails closed.
            }
        }
        return result;
    }

    public void emit(ScenarioEvidenceRecorder recorder, Map<RiskFactor, FactorEvidence> evidence) {
        if (recorder == null || evidence == null) throw new IllegalArgumentException("recorder and evidence are required");
        evidence.forEach((factor, value) -> {
            if (value == null) return;
            if (value.score() < 0 || value.score() > 2 || value.source().isBlank() || value.statement().isBlank()) {
                throw new IllegalArgumentException("Invalid risk evidence for " + factor);
            }
            recorder.record("RISK_FACTOR_EVIDENCE", "Source-backed risk factor evidence",
                    Map.of("factor", factor.name(), "score", String.valueOf(value.score()),
                            "source", value.source(), "statement", value.statement()));
        });
    }

    public record FactorEvidence(int score, String source, String statement) {
        public FactorEvidence {
            if (score < 0 || score > 2) throw new IllegalArgumentException("risk score must be 0..2");
            if (source == null || source.isBlank()) throw new IllegalArgumentException("risk source is required");
            if (statement == null || statement.isBlank()) throw new IllegalArgumentException("risk statement is required");
        }
    }
}
