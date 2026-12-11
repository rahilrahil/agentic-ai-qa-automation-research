# Confidence Threshold Freeze Record

**Freeze date:** 8 December 2026  
**Frozen threshold:** 70%  
**Frozen by:** Raheel Ahmed  
**Evidence basis:** historical 180-run Juice Shop comparison matrix (`matrix-parallel-2026-12-05T20-40-25`)

---

> **Current applicability note — 9 December 2026:** The 70% freeze below is a historical decision based on legacy `pilot-execution-v1` records. Those records do not satisfy the corrected comparison requirements. Do not report 70% as validated for the corrected study until the approved 360-run candidate matrix is analyzed and the decision record is updated.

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

This value was frozen for the earlier study design. Its use for the corrected study is pending revalidation against the approved 360-run matrix. Any change to the historical record must still follow a formal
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
| Corrected pilot | Pending explicit researcher approval and valid 360-run execution |
| DEC-10 in research-decision-register.md | Historical 70% freeze; revalidate before corrected-study use |
| Statistical reporting | Threshold freeze date and basis recorded here; paper must cite this document |
| Final threshold | Select from corrected candidate data; no corrected-study value currently claimed |
