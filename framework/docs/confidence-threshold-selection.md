# Confidence-threshold selection

The supervisor-approved candidate values are 60%, 70%, 80% and 90%. The framework does not choose a final value in advance.

After development/pilot measurements are available, `ConfidenceThresholdSelector` applies this fixed rule:

1. Ignore a candidate with zero recovery attempts because its false-healing rate is undefined.
2. Select the candidate with the lowest false-healing rate.
3. If rates tie, select the candidate with greater eligible-case coverage.
4. If coverage also ties, select the higher threshold.
5. Freeze the selected value explicitly before held-out testing.

Below the frozen value, automatic recovery must abstain. Recovery also requires Low risk and all other safety conditions. If no candidate has an acceptable measured result, automatic recovery remains disabled; the framework does not invent a threshold.

The selector and its tie/undefined-rate tests are in `src/main/java/com/raheel/agenticqa/safety/ConfidenceThresholdSelector.java` and `src/test/java/com/raheel/agenticqa/safety/ConfidenceThresholdSelectorTest.java`.

## Pilot measurement executed (03 December 2026)

The analysis script `scripts/analyze-confidence-thresholds.ps1` was run against the authoritative 50-record pilot directory. It found 26 diagnosed records with confidence values, but zero confidence values at or above 60%, 70%, 80% or 90%. More importantly, all 50 records had recovery denied while the threshold was unfrozen, so executed recovery attempts were zero for every candidate. Consequently, every candidate's false-healing rate is undefined and the selector correctly fails closed with `BLOCKED_NO_MEASURED_RECOVERY`.

The machine-readable result is `artifacts/confidence-threshold-analysis.json`. No threshold was frozen because selecting one would require inventing false-healing measurements.
