package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.config.FrozenConfigurationGuard;
import com.raheel.agenticqa.config.FrameworkConfig;

import java.nio.file.Path;
import java.util.Map;

/** Validates comparison-arm boundaries before an experiment is allowed to execute. */
public final class ComparisonOrchestrator {
    public ComparisonConditionPolicy validate(ComparisonCondition condition,
                                              String dataset,
                                              boolean sandboxAcknowledged,
                                              RiskAssessment risk) {
        if (dataset == null || dataset.isBlank()) throw new IllegalArgumentException("dataset is required");
        if ("held-out".equalsIgnoreCase(dataset)
                && condition != ComparisonCondition.P
                && condition != ComparisonCondition.P_RISK
                && condition != ComparisonCondition.P_CONFIDENCE
                && condition != ComparisonCondition.B1
                && condition != ComparisonCondition.B2) {
            throw new IllegalArgumentException("Unknown comparison condition for held-out data");
        }
        ComparisonConditionPolicy policy = ComparisonConditionPolicy.forCondition(condition);
        if (policy.sandboxRequired() && !sandboxAcknowledged) {
            throw new IllegalStateException("B2 requires a controlled sandbox with platform interlocks");
        }
        if (policy.riskGateActive() && (risk == null || !risk.evidenceComplete())) {
            throw new IllegalStateException("Risk-gated condition requires complete evidence-backed risk input");
        }
        return policy;
    }

    public ComparisonConditionPolicy validateB2(String dataset, Path manifest, RiskAssessment risk) {
        SandboxVerification.Result sandbox = new SandboxVerification().verify(manifest);
        if (!sandbox.verified()) throw new IllegalStateException(sandbox.explanation());
        return validate(ComparisonCondition.B2, dataset, true, risk);
    }

    /** Live browser B2 validation also proves the selected application URLs are local. */
    public ComparisonConditionPolicy validateB2(String dataset, Path manifest, RiskAssessment risk,
                                                FrameworkConfig config) {
        SandboxVerification.Result sandbox = new SandboxVerification().verify(manifest, config);
        if (!sandbox.verified()) throw new IllegalStateException(sandbox.explanation());
        return validate(ComparisonCondition.B2, dataset, true, risk);
    }

    /**
     * Validates an arm and the effective non-secret settings before held-out execution.
     * The guard is deliberately called at the orchestration boundary so a caller
     * cannot start a held-out run without the same frozen manifest used for planning.
     */
    public ComparisonConditionPolicy validateHeldOut(ComparisonCondition condition,
                                                     Path frozenManifest,
                                                     Map<String, String> effectiveSettings,
                                                     boolean sandboxAcknowledged,
                                                     RiskAssessment risk) {
        FrozenConfigurationGuard.verifyHeldOut(effectiveSettings, frozenManifest);
        return validate(condition, "held-out", sandboxAcknowledged, risk);
    }
}
