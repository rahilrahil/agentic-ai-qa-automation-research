package com.raheel.agenticqa.safety;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEvidenceReviewWorkflowTest {
    @Test
    void createsPendingTemplateFromPermittedEventsWithoutScores() throws Exception {
        var dir = Files.createTempDirectory("risk-review-");
        Files.writeString(dir.resolve("events.jsonl"), "{\"type\":\"DOM_SNAPSHOT\"}\n{\"type\":\"ORACLE_RESULT\"}\n");
        var template = new RiskEvidenceReviewWorkflow().prepareReviewTemplate(dir);
        String content = Files.readString(template);
        assertThat(content).contains("review.status=PENDING_REVIEW", "DOM_SNAPSHOT");
        assertThat(content).doesNotContain("ORACLE_RESULT");
        assertThat(content).doesNotContain("SINGLE_INTENT_MATCH");
    }

    @Test
    void unapprovedReviewCannotPass() throws Exception {
        var dir = Files.createTempDirectory("risk-review-");
        Files.writeString(dir.resolve("events.jsonl"), "{\"type\":\"SERVICE_HEALTH\"}\n");
        var template = new RiskEvidenceReviewWorkflow().prepareReviewTemplate(dir);
        assertThat(new RiskEvidenceReviewWorkflow().validateReviewedFile(template, dir).approved()).isFalse();
    }
}
