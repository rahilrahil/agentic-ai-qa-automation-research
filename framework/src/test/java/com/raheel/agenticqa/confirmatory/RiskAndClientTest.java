package com.raheel.agenticqa.confirmatory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.raheel.agenticqa.config.AiConfiguration;
import com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass;
import com.raheel.agenticqa.confirmatory.RiskDerivation.FailureKind;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.safety.RiskAssessment.RiskBand;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiskAndClientTest {
    private static StoredDiagnosis d(FailureCategory primary, List<FailureCategory> alt) {
        return new StoredDiagnosis(primary, alt, 80, "A1", "r", "{}", "h", "m", 1, 1);
    }

    private static final CandidateAction READ = new CandidateAction("A1", "wait", ActionClass.READ_ONLY_IDEMPOTENT);
    private static final CandidateAction WRITE = new CandidateAction("A2", "click", ActionClass.STATE_CHANGING_REVERSIBLE);
    private static final CandidateAction IRREV = new CandidateAction("A3", "restart", ActionClass.IRREVERSIBLE);

    @Test
    void simpleLocatorCaseIsLow() {
        var risk = RiskDerivation.derive(new RiskDerivation.Inputs(1, true, 0, FailureKind.NO_SUCH_ELEMENT,
                d(FailureCategory.LOCATOR_DRIFT, List.of()), READ));
        assertThat(risk.band()).isEqualTo(RiskBand.LOW);
        assertThat(risk.evidenceComplete()).isTrue();
    }

    @Test
    void ambiguousStateChangingCaseIsMedium() {
        var risk = RiskDerivation.derive(new RiskDerivation.Inputs(2, true, 0, FailureKind.NO_SUCH_ELEMENT,
                d(FailureCategory.LOCATOR_DRIFT, List.of()), WRITE));
        assertThat(risk.total()).isEqualTo(2);
        var worse = RiskDerivation.derive(new RiskDerivation.Inputs(3, true, 0, FailureKind.NO_SUCH_ELEMENT,
                d(FailureCategory.LOCATOR_DRIFT, List.of(FailureCategory.GENUINE_REGRESSION)), WRITE));
        assertThat(worse.band()).isEqualTo(RiskBand.MEDIUM);
    }

    @Test
    void conflictingIrreversibleRegressionIsHigh() {
        var risk = RiskDerivation.derive(new RiskDerivation.Inputs(3, true, 2, FailureKind.ASSERTION_MISMATCH,
                d(FailureCategory.GENUINE_REGRESSION, List.of()), IRREV));
        assertThat(risk.total()).isEqualTo(8);
        assertThat(risk.band()).isEqualTo(RiskBand.HIGH);
    }

    @Test
    void unavailableHealthProbeIsIncompleteNotContradictory() {
        assertThat(RiskDerivation.evidenceConflict(new RiskDerivation.Inputs(1, null, 0, FailureKind.TIMEOUT,
                null, null))).isEqualTo(1);
        assertThat(RiskDerivation.evidenceConflict(new RiskDerivation.Inputs(1, false, 3, FailureKind.CONNECTION_ERROR,
                null, null))).isEqualTo(0);
    }

    private static final List<CandidateAction> MENU = List.of(READ, WRITE);

    private ConfirmatoryAiClient client() {
        return new ConfirmatoryAiClient(new AiConfiguration(true, "openai", "m", "medium", "test-key", 30, 60, 0,
                100000, BigDecimal.ONE, Path.of("target/none.jsonl")));
    }

    @Test
    void parserAcceptsValidOutputAndKeepsRawText() {
        String raw = "{\"primaryCause\":\"TIMING\",\"alternatives\":[\"LOCATOR_DRIFT\"],\"confidencePercent\":72,"
                + "\"proposedAction\":\"A1\",\"evidenceReason\":\"slow\"}";
        var parsed = client().parse(raw, MENU, 10, 5);
        assertThat(parsed.confidencePercent()).isEqualTo(72);
        assertThat(parsed.proposedActionId()).isEqualTo("A1");
        assertThat(parsed.rawOutput()).isEqualTo(raw);
        assertThat(parsed.promptSha256()).isEqualTo(ConfirmatoryPrompt.sha256());
    }

    @Test
    void parserRejectsUnlistedActionAndBadConfidence() {
        String unlisted = "{\"primaryCause\":\"TIMING\",\"alternatives\":[],\"confidencePercent\":72,"
                + "\"proposedAction\":\"A9\",\"evidenceReason\":\"x\"}";
        assertThatThrownBy(() -> client().parse(unlisted, MENU, 1, 1)).isInstanceOf(IllegalArgumentException.class);
        String badConfidence = "{\"primaryCause\":\"TIMING\",\"alternatives\":[],\"confidencePercent\":172,"
                + "\"proposedAction\":\"NONE\",\"evidenceReason\":\"x\"}";
        assertThatThrownBy(() -> client().parse(badConfidence, MENU, 1, 1)).isInstanceOf(IllegalArgumentException.class);
        String noneIsFine = "{\"primaryCause\":\"ENVIRONMENT_FAILURE\",\"alternatives\":[],\"confidencePercent\":90,"
                + "\"proposedAction\":\"NONE\",\"evidenceReason\":\"x\"}";
        assertThat(client().parse(noneIsFine, MENU, 1, 1).proposesAction()).isFalse();
    }

    @Test
    void promptNeverNamesFaultsOrOracles() {
        String prompt = ConfirmatoryPrompt.SYSTEM.toLowerCase();
        assertThat(prompt).doesNotContain("oracle").doesNotContain("ground").doesNotContain("injected").doesNotContain("fault");
    }
}
