# Corrected framework and 360-run study plan

## Approved study scope

Supervisor approval on 9 December 2026 withdrew OrangeHRM from the study. The
comparison applications are OWASP Juice Shop 20.3.0 and Spring PetClinic. The
OrangeHRM comparison matrix was cancelled.

The corrected matrix is complete:

`5 conditions × 4 thresholds × 6 scenarios × 3 repeats = 360 records`

The six scenarios were:

- Juice Shop: locator drift, timing delay, Apple-search regression.
- PetClinic: owner-search locator drift, service outage, owner-list regression.

Both applications used the same five conditions (`P`, `P_RISK`, `P_CONFIDENCE`,
`B2`, `B1`), four thresholds (60%, 70%, 80%, 90%), and three repeats per
scenario/condition/threshold combination.

## Execution evidence

| Application | Result directory | Checkpoint | Full records | Schema | Run status | Reset verified | Oracle outcomes |
|---|---|---:|---:|---|---|---:|---|
| Juice Shop | `artifacts/results/juice-matrix-corrected-20261209` | 180/180 | 180 | `pilot-execution-v3` | 180 `PASSED` | 180/180 | 112 PASS, 60 FAIL, 8 UNKNOWN |
| PetClinic | `artifacts/results/petclinic-matrix-180-20261211-run` | 180/180 | 180 | `pilot-execution-v3` | 180 `PASSED` | 180/180 | 60 PASS, 120 FAIL, 0 UNKNOWN |
| **Total** | Both directories above | **360/360** | **360** | **v3** | **360 `PASSED`** | **360/360** | **172 PASS, 180 FAIL, 8 UNKNOWN** |

`status=PASSED` records successful scenario execution and reset lifecycle; it
does not mean the independent application oracle returned PASS. Oracle FAIL and
UNKNOWN outcomes remain in the dataset as measured results.

The user-requested readiness checks and isolated smoke records were written
outside these matrix directories and are not included in the 360 count. Earlier
`pilot-execution-v1` directories and OrangeHRM runs are historical evidence and
are excluded from this corrected dataset.

## Analysis and reconciliation status — 11 December 2026

1. Done: the analyzer ran on a merged copy of both `full/` folders (originals
   untouched) and produced `artifacts/comparison-matrix-analysis-v3-corrected.json`
   and `artifacts/comparison-matrix-supplement-v3-corrected.csv`. Totals match the
   table above (172 PASS, 180 FAIL, 8 UNKNOWN).
2. Done: paired analysis (Cochran's Q, exact McNemar with Holm) and
   false-healing calculation: 0 false heals in 101 recoveries, all on Juice Shop.
   No pairwise difference is significant after correction.
3. Done: manuscript rewritten as `artifacts/final-paper-2026-12-11.docx`. The
   CSV supplement exists locally; a public, retrievable archive is still pending.

## Next work

1. Restore AI-API access. `candidate-input-incomplete` (167 of 288 AI-condition
   records: all PetClinic AI, 21 Juice Shop B2, 2 Juice Shop P-CONFIDENCE) was
   traced to HTTP 429 from the provider on both attempts, persistent from 15:12 PKT
   on 10 December. Check provider quota/billing, verify with a preflight call,
   then re-run (affected cells only or the entire matrix: open decision DEC-17).
2. Redesign scenarios so conditions can differ: the PetClinic locator scenario
   passes in every condition with no recovery, and three scenarios fail by design.
3. Re-examine the confidence threshold on matched outputs after (1)-(2); AI
   confidence is near-saturated, so thresholds of 60-90% are not distinguishable
   on the current data.
4. Reconcile the 4 records with Java runtime 26.0.2.1+1-7 versus manifest 27.0.1.1+4-22.
5. Create a versioned public archive of the 360 records and supplement.

The 360 matrix execution and its analysis are complete. Pipeline completion,
scenario design and archive publication remain open.
