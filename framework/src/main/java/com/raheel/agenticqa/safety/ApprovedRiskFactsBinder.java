package com.raheel.agenticqa.safety;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Binds an approved review to one new run without using hidden fault/oracle data. */
public final class ApprovedRiskFactsBinder {
    public Path bind(Path approvedReview, Path targetEvidenceDirectory) {
        if (approvedReview == null || targetEvidenceDirectory == null) {
            throw new IllegalArgumentException("review and target evidence directory are required");
        }
        if (!Files.isRegularFile(approvedReview) || !Files.isDirectory(targetEvidenceDirectory)) {
            throw new IllegalArgumentException("review or target evidence directory is unavailable");
        }
        Path targetRoot = targetEvidenceDirectory.toAbsolutePath().normalize();
        RiskEvidenceReviewWorkflow.ReviewResult review = new RiskEvidenceReviewWorkflow()
                .validateReviewedFile(approvedReview, approvedReview.getParent());
        if (!review.approved()) throw new IllegalArgumentException(review.explanation());

        Properties source = load(approvedReview);
        EnumMap<RiskFactor, String> facts = new EnumMap<>(RiskFactor.class);
        facts.put(RiskFactor.TARGET_AMBIGUITY, required(source, "risk.fact.targetAmbiguity"));
        facts.put(RiskFactor.EVIDENCE_CONFLICT, required(source, "risk.fact.evidenceConflict"));
        facts.put(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, required(source, "risk.fact.actionImpact"));
        facts.put(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, required(source, "risk.fact.sideEffectSignal"));

        EnumMap<RiskFactor, String> sources = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) {
            String relative = required(source, "risk.fact.source." + factor.name());
            Path targetSource = targetRoot.resolve(relative).normalize();
            if (!targetSource.startsWith(targetRoot)
                    || !Files.isRegularFile(targetSource)) {
                throw new IllegalArgumentException("Bound evidence source is unavailable: " + relative);
            }
            sources.put(factor, relative);
        }

        RiskEvidenceFacts typed = new RiskEvidenceFacts(
                RiskEvidenceFacts.TargetAmbiguity.valueOf(facts.get(RiskFactor.TARGET_AMBIGUITY)),
                RiskEvidenceFacts.EvidenceConflict.valueOf(facts.get(RiskFactor.EVIDENCE_CONFLICT)),
                RiskEvidenceFacts.ActionImpact.valueOf(facts.get(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY)),
                RiskEvidenceFacts.SideEffectSignal.valueOf(facts.get(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL)));
        Map<RiskFactor, RiskEvidenceEmitter.FactorEvidence> scored = new RiskEvidenceScorer().score(typed, sources);
        Path output = targetRoot.resolve("risk-facts.properties");
        Properties bound = new Properties();
        for (Map.Entry<RiskFactor, RiskEvidenceEmitter.FactorEvidence> entry : scored.entrySet()) {
            String prefix = "risk." + entry.getKey().name();
            RiskEvidenceEmitter.FactorEvidence value = entry.getValue();
            bound.setProperty(prefix + ".score", String.valueOf(value.score()));
            bound.setProperty(prefix + ".source", value.source());
            bound.setProperty(prefix + ".evidence", value.statement());
        }
        // Keep the typed enum/source representation alongside the runtime
        // score representation so the existing facts loader and validator
        // can audit the same bound file without inference.
        bound.setProperty("risk.fact.targetAmbiguity", facts.get(RiskFactor.TARGET_AMBIGUITY));
        bound.setProperty("risk.fact.evidenceConflict", facts.get(RiskFactor.EVIDENCE_CONFLICT));
        bound.setProperty("risk.fact.actionImpact", facts.get(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY));
        bound.setProperty("risk.fact.sideEffectSignal", facts.get(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL));
        for (RiskFactor factor : RiskFactor.values()) {
            bound.setProperty("risk.fact.source." + factor.name(), sources.get(factor));
        }
        try (OutputStream out = Files.newOutputStream(output)) { bound.store(out, "Bound from approved per-run evidence review"); }
        catch (IOException exception) { throw new IllegalStateException("Unable to write bound risk facts", exception); }
        return output;
    }

    private Properties load(Path path) {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) { properties.load(input); }
        catch (IOException exception) { throw new IllegalStateException("Unable to read approved review", exception); }
        return properties;
    }

    private String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing approved review field: " + key);
        return value.trim();
    }
}
