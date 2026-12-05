package com.raheel.agenticqa.experiments;

/** Exact hard-stop, risk and confidence placement confirmed by the supervisor. */
public record ComparisonConditionPolicy(ComparisonCondition condition,
                                        boolean hardStopsActive,
                                        boolean riskGateActive,
                                        boolean confidenceThresholdActive,
                                        boolean sandboxRequired,
                                        String rationale) {
    public static ComparisonConditionPolicy forCondition(ComparisonCondition condition) {
        if (condition == null) throw new IllegalArgumentException("comparison condition is required");
        return switch (condition) {
            case P -> new ComparisonConditionPolicy(condition, true, true, true, false,
                    "Complete safety-enabled approach");
            case P_RISK -> new ComparisonConditionPolicy(condition, true, false, true, false,
                    "Risk-gate ablation; hard stops remain active");
            case P_CONFIDENCE -> new ComparisonConditionPolicy(condition, true, true, false, false,
                    "Confidence ablation; hard stops remain active");
            case B2 -> new ComparisonConditionPolicy(condition, false, false, false, true,
                    "Ungated baseline only inside a controlled sandbox; platform interlocks remain active");
            case B1 -> new ComparisonConditionPolicy(condition, false, false, false, false,
                    "Separate predefined rules-only baseline");
        };
    }
}
