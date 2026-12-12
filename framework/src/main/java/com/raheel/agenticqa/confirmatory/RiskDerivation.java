package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.safety.FourFactorRiskRubric;
import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.RiskFactor;
import java.util.EnumMap;
import java.util.Map;

/**
 * Derives the four-factor risk of a proposed recovery from the run's own permitted observations.
 *
 * <p>The pilot bound one hand-reviewed fact file to every run of a scenario, which made all 360 records
 * band LOW. Here each factor is computed per run by a fixed rule from evidence the agent is also allowed
 * to see, plus the stored diagnosis. No rule reads the injected fault, the scenario category or an
 * oracle result, so the derivation cannot leak ground truth into the gate. The rules are part of the
 * study lock and are unit-tested.
 */
public final class RiskDerivation {
    private RiskDerivation() { }

    /** How the failing step itself failed, read from the exception class, never from the fault. */
    public enum FailureKind { NO_SUCH_ELEMENT, TIMEOUT, CONNECTION_ERROR, ASSERTION_MISMATCH, OTHER }

    /**
     * @param plausibleTargetCount visible interactive elements whose text, id, name or label matches the
     *                             intended action's target tokens (counted on the failure-time DOM)
     * @param healthEndpointUp     result of the application health probe; null when unavailable
     * @param errorSignalCount     console errors plus failed network requests observed in the run
     */
    public record Inputs(int plausibleTargetCount, Boolean healthEndpointUp, int errorSignalCount,
                         FailureKind failureKind, StoredDiagnosis diagnosis,
                         CandidateAction proposedAction) { }

    public static RiskAssessment derive(Inputs in) {
        EnumMap<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
        EnumMap<RiskFactor, String> statements = new EnumMap<>(RiskFactor.class);

        int ambiguity = in.plausibleTargetCount() <= 1 ? 0 : in.plausibleTargetCount() == 2 ? 1 : 2;
        scores.put(RiskFactor.TARGET_AMBIGUITY, ambiguity);
        statements.put(RiskFactor.TARGET_AMBIGUITY,
                "plausible matching targets on failure-time DOM: " + in.plausibleTargetCount());

        int conflict = evidenceConflict(in);
        scores.put(RiskFactor.EVIDENCE_CONFLICT, conflict);
        statements.put(RiskFactor.EVIDENCE_CONFLICT, "failureKind=" + in.failureKind() + ", health="
                + in.healthEndpointUp() + ", errorSignals=" + in.errorSignalCount());

        int impact = in.proposedAction() == null ? 0 : switch (in.proposedAction().actionClass()) {
            case READ_ONLY_IDEMPOTENT -> 0;
            case STATE_CHANGING_REVERSIBLE -> 1;
            case IRREVERSIBLE -> 2;
        };
        scores.put(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, impact);
        statements.put(RiskFactor.ACTION_IMPACT_OR_REVERSIBILITY, in.proposedAction() == null
                ? "no action proposed" : "action class " + in.proposedAction().actionClass());

        int regression = regressionSignal(in.diagnosis());
        scores.put(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, regression);
        statements.put(RiskFactor.REGRESSION_OR_SIDE_EFFECT_SIGNAL, in.diagnosis() == null
                ? "no diagnosis" : "diagnosis primary=" + in.diagnosis().primaryCause() + ", alternatives="
                + in.diagnosis().alternatives());

        return new FourFactorRiskRubric().assess(scores, statements);
    }

    /** 0 sources agree, 1 incomplete but not contradictory, 2 sources conflict. */
    static int evidenceConflict(Inputs in) {
        if (in.healthEndpointUp() == null) return 1;
        boolean envSignal = !in.healthEndpointUp() || in.errorSignalCount() > 0;
        boolean envFailure = in.failureKind() == FailureKind.CONNECTION_ERROR;
        boolean timeFailure = in.failureKind() == FailureKind.TIMEOUT;
        boolean structuralFailure = in.failureKind() == FailureKind.NO_SUCH_ELEMENT
                || in.failureKind() == FailureKind.ASSERTION_MISMATCH;
        if (envFailure && in.healthEndpointUp()) return 2;
        if (envSignal && structuralFailure) return 2;
        return 0;
    }

    /** Uses the stored diagnosis only: primary regression is direct wrong behaviour, an alternative is a concern. */
    static int regressionSignal(StoredDiagnosis diagnosis) {
        if (diagnosis == null) return 0;
        if (diagnosis.primaryCause() == FailureCategory.GENUINE_REGRESSION) return 2;
        return diagnosis.alternatives().contains(FailureCategory.GENUINE_REGRESSION) ? 1 : 0;
    }

    /** Convenience view of the assessment as a plain map for the run record. */
    public static Map<String, Integer> scoresByName(RiskAssessment assessment) {
        EnumMap<RiskFactor, Integer> ordered = new EnumMap<>(RiskFactor.class);
        ordered.putAll(assessment.scores());
        Map<String, Integer> result = new java.util.LinkedHashMap<>();
        ordered.forEach((factor, score) -> result.put(factor.name(), score));
        return result;
    }
}
