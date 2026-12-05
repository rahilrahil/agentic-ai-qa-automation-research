package com.raheel.agenticqa.experiments;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.raheel.agenticqa.agent.DiagnosisOutcome;
import com.raheel.agenticqa.agent.DiagnosisResult;
import com.raheel.agenticqa.oracle.OracleResult;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.SafetyDecision;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Versioned, append-only research record for one complete pilot repeat.
 * Unknown/unavailable phases stay explicit instead of being converted to PASS.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PilotExecutionRecord(
        String schemaVersion,
        String scenarioId,
        int repeatNumber,
        String status,
        String incompleteReason,
        Instant startedAt,
        Instant completedAt,
        long durationMillis,
        String evidencePath,
        DiagnosisSnapshot diagnosis,
        RiskSnapshot risk,
        SafetySnapshot safety,
        RecoverySnapshot recovery,
        OracleSnapshot oracle,
        ResetSnapshot reset,
        ApiUsageSnapshot apiUsage) {

    public static final String SCHEMA_VERSION = "pilot-execution-v1";

    public PilotExecutionRecord {
        if (!SCHEMA_VERSION.equals(schemaVersion)) throw new IllegalArgumentException("Unsupported record schema");
        if (scenarioId == null || scenarioId.isBlank()) throw new IllegalArgumentException("scenarioId is required");
        if (repeatNumber < 1 || repeatNumber > 5) throw new IllegalArgumentException("repeatNumber must be 1..5");
        if (status == null || status.isBlank()) throw new IllegalArgumentException("status is required");
        if (startedAt == null || completedAt == null) throw new IllegalArgumentException("timestamps are required");
        if (durationMillis < 0) throw new IllegalArgumentException("durationMillis must not be negative");
        if (diagnosis == null || risk == null || safety == null || recovery == null
                || oracle == null || reset == null || apiUsage == null) {
            throw new IllegalArgumentException("All phase snapshots are required; use explicit unavailable values");
        }
    }

    public static PilotExecutionRecord fromPipeline(String scenarioId, int repeatNumber,
                                                     Instant startedAt, Instant completedAt,
                                                     String evidencePath,
                                                     PilotCasePipeline.PilotCaseResult result,
                                                     ApiUsageSnapshot apiUsage) {
        DiagnosisSnapshot diagnosis = DiagnosisSnapshot.from(result.diagnosis());
        RiskSnapshot risk = RiskSnapshot.from(result.decision() == null ? null : result.decision().reasonCode());
        SafetySnapshot safety = SafetySnapshot.from(result.decision());
        RecoverySnapshot recovery = RecoverySnapshot.from(result.recovery());
        OracleSnapshot oracle = new OracleSnapshot(result.oracleVerified(),
                result.oracleVerified() ? "KNOWN" : "UNKNOWN", result.explanation());
        ResetSnapshot reset = new ResetSnapshot(result.resetRequired(), result.oracleVerified(),
                result.explanation());
        return new PilotExecutionRecord(SCHEMA_VERSION, scenarioId, repeatNumber,
                result.status().name(), result.status().name().equals("INCOMPLETE") ? result.explanation() : null,
                startedAt, completedAt, Math.max(0, completedAt.toEpochMilli() - startedAt.toEpochMilli()),
                evidencePath, diagnosis, risk, safety, recovery, oracle, reset, apiUsage);
    }

    /** Creates a complete record for the Cucumber boundary when the phase values are explicit. */
    public static PilotExecutionRecord fromCucumber(String scenarioId, int repeatNumber,
                                                     Instant startedAt, Instant completedAt,
                                                     String evidencePath, String status,
                                                     String incompleteReason,
                                                     DiagnosisOutcome diagnosisOutcome,
                                                     RiskAssessment riskAssessment,
                                                     SafetyDecision safetyDecision,
                                                     BoundedRecoveryExecutor.RecoveryResult recoveryResult,
                                                     OracleResult oracleResult,
                                                     boolean resetVerified) {
        return fromCucumber(scenarioId, repeatNumber, startedAt, completedAt, evidencePath, status,
                incompleteReason, diagnosisOutcome, riskAssessment, safetyDecision, recoveryResult, oracleResult,
                resetVerified, ApiUsageSnapshot.unavailable());
    }

    public static PilotExecutionRecord fromCucumber(String scenarioId, int repeatNumber,
                                                     Instant startedAt, Instant completedAt,
                                                     String evidencePath, String status,
                                                     String incompleteReason,
                                                     DiagnosisOutcome diagnosisOutcome,
                                                     RiskAssessment riskAssessment,
                                                     SafetyDecision safetyDecision,
                                                     BoundedRecoveryExecutor.RecoveryResult recoveryResult,
                                                     OracleResult oracleResult,
                                                     boolean resetVerified,
                                                     ApiUsageSnapshot apiUsage) {
        return new PilotExecutionRecord(SCHEMA_VERSION, scenarioId, repeatNumber, status, incompleteReason,
                startedAt, completedAt, Math.max(0, completedAt.toEpochMilli() - startedAt.toEpochMilli()),
                evidencePath, DiagnosisSnapshot.from(diagnosisOutcome), RiskSnapshot.from(riskAssessment),
                SafetySnapshot.from(safetyDecision), RecoverySnapshot.from(recoveryResult),
                new OracleSnapshot(oracleResult != null, oracleResult == null ? "NOT_EXECUTED" : oracleResult.outcome().name(),
                        oracleResult == null ? "NOT_EXECUTED" : oracleResult.evidence()),
                new ResetSnapshot(true, resetVerified, resetVerified ? "Baseline reset verified" : "Reset verification failed"),
                apiUsage == null ? ApiUsageSnapshot.unavailable() : apiUsage);
    }

    public record DiagnosisSnapshot(boolean executed, String primaryCause, List<String> alternatives,
                                    Integer confidencePercent, String abstentionReason) {
        static DiagnosisSnapshot from(DiagnosisOutcome outcome) {
            if (outcome == null) return new DiagnosisSnapshot(false, null, List.of(), null, "NOT_EXECUTED");
            if (outcome.abstained()) return new DiagnosisSnapshot(true, null, List.of(), null, outcome.abstentionReason());
            DiagnosisResult result = outcome.diagnosis().orElseThrow();
            return new DiagnosisSnapshot(true, result.primaryCause().name(),
                    result.alternatives().stream().map(Enum::name).toList(), result.confidencePercent(), null);
        }
    }

    public record RiskSnapshot(boolean evaluated, Map<String, Integer> factorScores, Integer total,
                               String band, boolean evidenceComplete, String explanation) {
        static RiskSnapshot from(String explanation) {
            return new RiskSnapshot(false, Map.of(), null, "UNKNOWN", false,
                    explanation == null ? "NOT_EXECUTED" : explanation);
        }
        static RiskSnapshot from(RiskAssessment assessment) {
            if (assessment == null) return from((String) null);
            return new RiskSnapshot(true, assessment.scores().entrySet().stream()
                    .collect(java.util.stream.Collectors.toUnmodifiableMap(e -> e.getKey().name(), Map.Entry::getValue)),
                    assessment.total(), assessment.band().name(), assessment.evidenceComplete(), assessment.explanation());
        }
    }

    public record SafetySnapshot(boolean evaluated, boolean recoveryPermitted, String reasonCode, String explanation) {
        static SafetySnapshot from(SafetyDecision decision) {
            return decision == null ? new SafetySnapshot(false, false, "NOT_EXECUTED", "Safety decision not executed")
                    : new SafetySnapshot(true, decision.recoveryPermitted(), decision.reasonCode(), decision.explanation());
        }
    }

    public record RecoverySnapshot(boolean attempted, boolean executed, String reasonCode, String explanation) {
        static RecoverySnapshot from(BoundedRecoveryExecutor.RecoveryResult recovery) {
            return recovery == null ? new RecoverySnapshot(false, false, "NOT_ATTEMPTED", "Recovery was not attempted")
                    : new RecoverySnapshot(true, recovery.executed(), recovery.reasonCode(), recovery.explanation());
        }
    }

    public record OracleSnapshot(boolean executed, String outcome, String evidence) { }

    public record ResetSnapshot(boolean attempted, boolean verified, String explanation) { }

    public record ApiUsageSnapshot(boolean attempted, Long latencyMillis, Integer attempts,
                                   Boolean deadlineExceeded, Long inputTokens, Long outputTokens,
                                   Long reasoningTokens, String estimatedCostUsd, String outcome) {
        public static ApiUsageSnapshot unavailable() {
            return new ApiUsageSnapshot(false, null, null, null, null, null, null, null, "NOT_CAPTURED");
        }
    }
}
