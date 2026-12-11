package com.raheel.agenticqa.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.evidence.EvidencePackage;

import java.util.Objects;

/** Connects the approved agent-visible evidence contract to the bounded OpenAI client. */
public final class BoundedFailureDiagnosisAgent implements FailureDiagnosisAgent {
    private final AiConfiguration configuration;
    private final OpenAiResponsesClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public BoundedFailureDiagnosisAgent(AiConfiguration configuration) {
        this(configuration, new OpenAiResponsesClient());
    }

    BoundedFailureDiagnosisAgent(AiConfiguration configuration, OpenAiResponsesClient client) {
        this.configuration = Objects.requireNonNull(configuration, "configuration is required");
        this.client = Objects.requireNonNull(client, "client is required");
    }

    @Override
    public DiagnosisOutcome diagnose(EvidencePackage evidence) {
        Objects.requireNonNull(evidence, "evidence is required");
        ObjectNode request = mapper.createObjectNode();
        request.put("model", configuration.model());
        ObjectNode reasoning = request.putObject("reasoning");
        reasoning.put("effort", configuration.reasoningEffort());
        ArrayNode input = request.putArray("input");
        ObjectNode userMessage = input.addObject();
        userMessage.put("role", "user");
        ArrayNode content = userMessage.putArray("content");
        content.addObject().put("type", "input_text")
                .put("text", DiagnosisPrompt.SYSTEM + "\n\nPERMITTED EVIDENCE:\n" + evidenceText(evidence));
        evidence.screenshotDataUrl().ifPresent(image ->
                content.addObject().put("type", "input_image").put("image_url", image).put("detail", "low"));
        SafeDiagnosisParser.ParseResult result = client.diagnose(configuration, request.toString());
        return result.diagnosis().map(DiagnosisOutcome::diagnosed)
                .orElseGet(() -> DiagnosisOutcome.abstained(result.abstentionReason()));
    }

    private String evidenceText(EvidencePackage evidence) {
        ObjectNode value = mapper.createObjectNode();
        value.put("failedStep", evidence.failedStep());
        value.put("errorMessage", evidence.errorMessage());
        value.put("stackTrace", evidence.stackTrace());
        value.putPOJO("intendedAction", evidence.intendedAction());
        value.put("domOrAccessibility", evidence.domOrAccessibility().orElse("[UNAVAILABLE]"));
        value.put("screenshotAvailable", evidence.screenshotDataUrl().isPresent());
        value.put("screenshotSha256", evidence.screenshotSha256().orElse("[UNAVAILABLE]"));
        value.put("environmentStatus", evidence.environmentStatus().orElse("[UNAVAILABLE]"));
        value.putPOJO("permittedRunObservations", evidence.permittedRunObservations());
        value.putPOJO("recentRunHistory", evidence.recentRunHistory());
        return value.toString();
    }
}
