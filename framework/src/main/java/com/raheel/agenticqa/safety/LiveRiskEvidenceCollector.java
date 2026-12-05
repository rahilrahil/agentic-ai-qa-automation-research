package com.raheel.agenticqa.safety;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Persists a per-run, agent-safe risk-evidence snapshot from the permitted event log.
 * It never reads hidden fault labels, oracle results or ground-truth fields.
 */
public final class LiveRiskEvidenceCollector {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final List<String> ALLOWED_EVENT_TYPES = java.util.Arrays.stream(PermittedRiskEvidenceSource.values())
            .map(Enum::name).toList();

    public Collection collectAndPersist(Path evidenceDirectory) {
        if (evidenceDirectory == null || !Files.isDirectory(evidenceDirectory)) {
            throw new IllegalArgumentException("evidenceDirectory must exist");
        }
        Path events = evidenceDirectory.resolve("events.jsonl");
        EnumMap<RiskFactor, Statement> statements = new EnumMap<>(RiskFactor.class);
        Map<String, Integer> eventCounts = new java.util.LinkedHashMap<>();
        if (Files.isRegularFile(events)) {
            try {
                for (String line : Files.readAllLines(events)) {
                    JsonNode node = MAPPER.readTree(line);
                    String type = node.path("type").asText("");
                    if (!ALLOWED_EVENT_TYPES.contains(type)) continue;
                    eventCounts.merge(type, 1, Integer::sum);
                    if ("RISK_FACTOR_EVIDENCE".equals(type)) {
                        RiskFactor factor = parseFactor(node.path("factor").asText(null));
                        if (factor != null) {
                            Integer score = node.has("score") && node.path("score").canConvertToInt()
                                    ? node.path("score").intValue() : null;
                            String source = node.path("source").asText("").trim();
                            String statement = node.path("statement").asText("").trim();
                            if (!source.isBlank() && !statement.isBlank()) {
                                statements.put(factor, new Statement(score, source, statement));
                            }
                        }
                    }
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to read permitted evidence events", exception);
            }
        }
        List<FactorEvidence> factors = new ArrayList<>();
        for (RiskFactor factor : RiskFactor.values()) {
            Statement statement = statements.get(factor);
            factors.add(new FactorEvidence(factor.name(), statement == null ? null : statement.score(),
                    statement == null ? "events.jsonl" : statement.source(),
                    statement == null ? "No explicit source-backed score was emitted" : statement.statement()));
        }
        Collection collection = new Collection("risk-evidence-v1", Instant.now().toString(),
                Map.copyOf(eventCounts), List.copyOf(factors));
        try {
            Files.writeString(evidenceDirectory.resolve("risk-evidence.json"),
                    MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(collection));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist risk evidence", exception);
        }
        return collection;
    }

    private RiskFactor parseFactor(String value) {
        if (value == null) return null;
        try { return RiskFactor.valueOf(value.trim()); }
        catch (IllegalArgumentException ignored) { return null; }
    }

    private record Statement(Integer score, String source, String statement) { }

    public record Collection(String schemaVersion, String generatedAt,
                             Map<String, Integer> eventCounts,
                             List<FactorEvidence> factors) { }

    public record FactorEvidence(String factor, Integer score, String source, String statement) { }
}
