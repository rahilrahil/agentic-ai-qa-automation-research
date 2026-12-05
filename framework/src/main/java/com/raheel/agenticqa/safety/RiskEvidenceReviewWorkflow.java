package com.raheel.agenticqa.safety;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/** Generates and validates a human/researcher review gate without inventing risk scores. */
public final class RiskEvidenceReviewWorkflow {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public Path prepareReviewTemplate(Path evidenceDirectory) {
        if (evidenceDirectory == null || !Files.isDirectory(evidenceDirectory)) {
            throw new IllegalArgumentException("evidenceDirectory must exist");
        }
        Set<String> sources = new LinkedHashSet<>();
        Path events = evidenceDirectory.resolve("events.jsonl");
        if (Files.isRegularFile(events)) {
            try {
                for (String line : Files.readAllLines(events)) {
                    JsonNode node = MAPPER.readTree(line);
                    String type = node.path("type").asText("");
                    try { PermittedRiskEvidenceSource.valueOf(type); sources.add(type); }
                    catch (IllegalArgumentException ignored) { }
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to inspect permitted evidence", exception);
            }
        }
        Path template = evidenceDirectory.resolve("risk-facts-review.properties");
        String content = "# PENDING_REVIEW: values must be completed from permitted evidence only.\n"
                + "review.status=PENDING_REVIEW\nreviewer=\nreviewedAt=\n"
                + "available.sources=" + String.join(",", sources) + "\n"
                + "risk.fact.targetAmbiguity=\n"
                + "risk.fact.evidenceConflict=\n"
                + "risk.fact.actionImpact=\n"
                + "risk.fact.sideEffectSignal=\n"
                + "risk.fact.source.TARGET_AMBIGUITY=\n"
                + "risk.fact.source.EVIDENCE_CONFLICT=\n"
                + "risk.fact.source.ACTION_IMPACT_OR_REVERSIBILITY=\n"
                + "risk.fact.source.REGRESSION_OR_SIDE_EFFECT_SIGNAL=\n";
        try { Files.writeString(template, content); }
        catch (IOException exception) { throw new IllegalStateException("Unable to write review template", exception); }
        return template;
    }

    public ReviewResult validateReviewedFile(Path factsPath, Path evidenceDirectory) {
        if (factsPath == null || !Files.isRegularFile(factsPath)) return new ReviewResult(false, "review file unavailable");
        try {
            java.util.Properties p = new java.util.Properties();
            try (var input = Files.newInputStream(factsPath)) { p.load(input); }
            if (!"APPROVED".equals(p.getProperty("review.status"))) return new ReviewResult(false, "review is not APPROVED");
            if (blank(p.getProperty("reviewer")) || blank(p.getProperty("reviewedAt"))) return new ReviewResult(false, "reviewer and reviewedAt are required");
        } catch (IOException exception) { return new ReviewResult(false, "review file unreadable"); }
        RiskFactsValidator.Result facts = new RiskFactsValidator().validate(factsPath, evidenceDirectory);
        return facts.valid() ? new ReviewResult(true, "Approved review and all source paths verified")
                : new ReviewResult(false, facts.explanation());
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }

    public record ReviewResult(boolean approved, String explanation) { }
}
