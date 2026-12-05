package com.raheel.agenticqa.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.core.model.FailureCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Strictly parses model output; invalid output becomes an explicit abstention. */
public final class SafeDiagnosisParser {
    private final ObjectMapper mapper = new ObjectMapper();

    public ParseResult parse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return ParseResult.abstained("AI response was missing");
        }
        try {
            String normalized = responseBody.trim();
            if (normalized.startsWith("```") && normalized.endsWith("```")) {
                normalized = normalized.substring(3, normalized.length() - 3).trim();
                if (normalized.startsWith("json")) normalized = normalized.substring(4).trim();
            }
            int firstObject = normalized.indexOf('{');
            int lastObject = normalized.lastIndexOf('}');
            if (firstObject >= 0 && lastObject > firstObject) {
                normalized = normalized.substring(firstObject, lastObject + 1);
            }
            JsonNode root = mapper.readTree(normalized);
            String primary = text(root, "primaryCause");
            JsonNode alternativesNode = root.get("alternatives");
            if (alternativesNode == null || !alternativesNode.isArray() || alternativesNode.size() > 2) {
                return ParseResult.abstained("AI alternatives must be an array containing at most two values");
            }
            List<FailureCategory> alternatives = new ArrayList<>();
            for (JsonNode value : alternativesNode) {
                alternatives.add(category(value.asText()));
            }
            JsonNode confidence = root.get("confidencePercent");
            if (confidence == null || !confidence.isIntegralNumber() || confidence.intValue() < 0
                    || confidence.intValue() > 100) {
                return ParseResult.abstained("AI confidencePercent must be an integer from 0 to 100");
            }
            String reason = text(root, "evidenceReason");
            return ParseResult.accepted(new DiagnosisResult(category(primary), alternatives,
                    confidence.intValue(), reason));
        } catch (Exception exception) {
            return ParseResult.abstained("AI response was malformed: " + exception.getMessage());
        }
    }

    private String text(JsonNode root, String field) {
        JsonNode value = root.get(field);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.asText().trim();
    }

    private FailureCategory category(String value) {
        return FailureCategory.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public record ParseResult(Optional<DiagnosisResult> diagnosis, String abstentionReason) {
        public static ParseResult accepted(DiagnosisResult diagnosis) {
            return new ParseResult(Optional.of(diagnosis), "");
        }

        public static ParseResult abstained(String reason) {
            return new ParseResult(Optional.empty(), reason);
        }

        public boolean abstained() {
            return diagnosis.isEmpty();
        }
    }
}
