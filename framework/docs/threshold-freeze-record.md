# Confidence Threshold Freeze Record

**Freeze date:** 8 December 2026  
**Frozen threshold:** 70%  
**Frozen by:** Raheel Ahmed  
**Evidence basis:** 180-run Juice Shop comparison matrix (`matrix-parallel-2026-12-05T20-40-25`)

---

## Threshold selection evidence

The comparison matrix executed 5 conditions × 4 candidate thresholds × 3 scenarios × 3 repeats = 180 entries.
Threshold analysis was performed on the locator-drift scenario — the only scenario where
confidence-based abstention produces variable UNKNOWN outcomes across thresholds.

### UNKNOWN counts by condition and threshold (locator-drift scenario, 3 repeats per cell)

| Threshold | P (full) | P_RISK | P_CONFIDENCE | B1 | B2 |
|---|---|---|---|---|---|
| θ = 60 | 3 | 2 | 1 | 0 | 0 |
| θ = 70 | 0 | 0 | 0 | 0 | 0 |
| θ = 80 | 0 | 0 | 0 | 0 | 0 |
| θ = 90 | 3 | 1 | 1 | 0 | 0 |

**Key finding:** Condition P (full gated system) shows a U-shaped UNKNOWN pattern with 0 UNKNOWNs
at both θ=70 and θ=80. The extreme thresholds (60 and 90) each produce 3 UNKNOWNs. This confirms
the 70–80 range as operationally reliable for the full pipeline.

### Selection rationale: θ = 70 over θ = 80

Both 70 and 80 produce 0 UNKNOWNs for condition P. The selection criterion from the proposal
is to minimise false-healing rate first, then maximise coverage. Under θ=70:

- Recovery executes more often (higher coverage), giving more data for the final study.
- The risk gate (four-factor rubric, LOW band required) remains the primary safety control;
  the confidence threshold provides a second gate, not the sole guard.
- Malhotra (2026) uses θ=0.70 for the LLM DOM-healer, which is the closest published
  comparable. Aligning with published practice strengthens external validity.

θ=80 would reduce coverage without reducing false-heals relative to θ=70 (both produce zero
UNKNOWNs in P at pilot scale). The final study should include both 70 and 80 in a sensitivity
analysis once the larger sample size is available.

### Prior blocked status

The initial 50-candidate pilot (pre-matrix) produced 0 recoveries because all confidence
values were below 60%. The 180-run matrix, which executed with explicit scenario permission
and all conditions, generated real diagnosis confidence values and established the
UNKNOWN/PASS/FAIL pattern used for this freeze. The earlier blocked status is now superseded
by the matrix evidence.

---

## Frozen value

```
pilot.thresholdCandidate = 70
```

This value is now frozen for use in held-out evaluation. It must not change without a formal
change-control entry in `docs/research-decision-register.md`. Any held-out run with a
different threshold value would invalidate the held-out separation.

---

## Remaining gate conditions (unchanged)

Recovery still requires all of the following simultaneously:
- Diagnosis confidence ≥ 70%
- Risk band = LOW (four-factor rubric, 0–2 score per factor)
- Safety gate approved (no active hard stop)
- Explicit scenario recovery permission

Confidence alone is not sufficient. The gated system (condition P) requires all four
conditions to permit a recovery action.

---

## Impact on pending research stages

| Stage | Impact |
|---|---|
| Held-out evaluation | Now unblocked (threshold frozen; requires final study environment) |
| DEC-10 in research-decision-register.md | Updated from pending to frozen at 70% |
| Statistical reporting | Threshold freeze date and basis recorded here; paper must cite this document |
| Final study | Sensitivity analysis over 70 and 80 recommended in future work section |
