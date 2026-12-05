package com.raheel.agenticqa.safety;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Loads per-run risk scores only when each score has a traceable evidence statement. */
public final class RiskEvidenceLoader {
    private final FourFactorRiskRubric rubric = new FourFactorRiskRubric();

    public RiskAssessment load(Path propertiesPath) {
        if (propertiesPath == null || !Files.isRegularFile(propertiesPath)) {
            return unknown("Risk-evidence file is unavailable");
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(propertiesPath)) {
            properties.load(input);
        } catch (IOException exception) {
            return unknown("Risk-evidence file could not be read: " + exception.getClass().getSimpleName());
        }

        EnumMap<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
        EnumMap<RiskFactor, String> evidence = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) {
            String prefix = "risk." + factor.name() + ".";
            String scoreText = properties.getProperty(prefix + "score");
            String evidenceText = properties.getProperty(prefix + "evidence");
            String sourceText = properties.getProperty(prefix + "source");
            if (scoreText == null || evidenceText == null || evidenceText.isBlank()
                    || sourceText == null || sourceText.isBlank()) {
                return unknown("Missing score or evidence for " + factor);
            }
            try {
                scores.put(factor, Integer.parseInt(scoreText.trim()));
            } catch (NumberFormatException exception) {
                return unknown("Invalid score for " + factor);
            }
            evidence.put(factor, sourceText.trim() + ": " + evidenceText.trim());
        }
        return rubric.assess(scores, evidence);
    }

    private RiskAssessment unknown(String explanation) {
        return new RiskAssessment(Map.of(), 0, RiskAssessment.RiskBand.UNKNOWN, false, explanation);
    }
}
