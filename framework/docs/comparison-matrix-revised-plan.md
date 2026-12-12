# Corrected framework and 360-run study plan

## Accepted assembled dataset — 12 December 2026

The analysis-ready local dataset is
`artifacts/results/assembled-final-360-20261212-v2/`; do not use the earlier
incomplete assembly attempt at `assembled-final-360-20261212/`, which has only
120 copied rows (one repeat per design cell) and is marked `NOT_OFFICIAL.txt`.
The accepted `full/`
tree has 360 byte-identical copies, 360 unique matrix keys, all records at
schema `pilot-execution-v3`, all run statuses `PASSED`, and all resets verified.
The analyzer's `-RequireAllAiDiagnosed` gate passed.

| Application/scenario subset | Source directory | Included rows | Provenance classification |
|---|---|---:|---|
| PetClinic, all three scenarios | `petclinic-matrix-complete-20261211` | 180 | 36 original, 144 429-rerun |
| Juice Shop locator and regression | `juice-matrix-complete-20261211` | 120 | 103 original, 17 429-rerun |
| Juice Shop timing | `juice-timing-rerun-20261212` | 60 | 60 timing-rerun |
| **Total** |  | **360** | **139 original, 161 429-rerun, 60 timing-rerun** |

The original 167 AI calls without diagnoses were confirmed in the source
records: 144 PetClinic and 23 Juice Shop (6 locator, 11 regression, 6 timing).
The accepted dataset has no missing AI diagnosis: PetClinic's 144 and Juice
Shop's 17 non-timing affected cells use successful 429-rerun records; all 60
timing cells use the clean timing rerun, covering the remaining six affected
timing cells as well.

The 60 original contaminated timing rows from
`juice-matrix-corrected-20261209` and 60 intervening timing rows from
`juice-matrix-complete-20261211` are copied into
`artifacts/results/superseded-timing-contaminated-20261212/` and excluded from
the accepted `full/` set. Source records are retained. The previously
INCOMPLETE Juice Shop B2/90 Apple-regression repeat 1 was copied with its
controlled-flow failure text to
`artifacts/results/superseded-incomplete-juice-b2-90-20261212/`; the fresh
repeat-1 run and repeats 2–3 completed successfully.

Validation and analysis artifacts:

- `artifacts/results/assembled-final-360-20261212-v2/record-provenance.csv`
  and `provenance-summary.csv` list the row-level source and grouped counts.
- `artifacts/comparison-matrix-analysis-v3-final-20261212.json` and
  `artifacts/comparison-matrix-supplement-v3-final-20261212.csv` contain the
  new analysis and sanitized 360-row supplement.
- `artifacts/comparison-matrix-sensitivity-excluding-java26-20261212.json`
  records the sensitivity check. It excludes the three Juice Shop locator P/60
  repeats 1–3 that report Java `26.0.2.1+1-7`; the other 357 rows report Java
  `27.0.1.1+4-22`.

The new analysis reports oracle totals 179 PASS, 180 FAIL, 1 UNKNOWN; 131
recovery executions and 0 false heals; Cochran's Q=4.0, df=4, p=0.40600585;
and ten exact paired McNemar comparisons with Holm-adjusted p=1.0 for each.
All 288 AI-condition rows have a diagnosis. The per-run cost field is blank,
so monetary cost is not recorded. Full category, confidence, application, and
sensitivity results are in the linked local JSON/CSV artifacts and the dated
implementation-status entry. These results do not themselves freeze a new
confidence threshold or sample size.

The B2/90 Apple-regression repeats 1–3 all have verified injected-fault
validation, `PASSED` run status, reset verification, and oracle FAIL. Each AI
diagnosis labeled the failure `ENVIRONMENT_FAILURE`, so all three are
diagnosis errors. B2 and B1 oracle/recovery counts are otherwise constant at
each threshold: 9 PASS / 9 FAIL per 18-row arm, with 9 B2 recoveries and 3 B1
recoveries per arm.

The paper was not edited. The 11 December manuscript must be reconciled to
these new analysis artifacts before submission.

## Validity correction — 12 December 2026

The 11 December execution table below is retained as a record of what ran, but
the Juice Shop timing portion is **not a valid isolated timing measurement**.
Code and evidence audit found the locator-failure signal in all 60 timing rows
from `artifacts/results/juice-matrix-corrected-20261209/full`. Keep those rows
unchanged as historical evidence; exclude them from timing conclusions. The
clean timing rerun is complete, but the combined analysis still needs to be
regenerated using its records.

The reset lifecycle now rebuilds Juice Shop's generated frontend bundle after
the locator variant is reverted. A no-API B1 locator-then-timing verification
passed 2/2 scenarios, 15/15 steps, both oracles, and both reset checks. Its
records are in `artifacts/results/reset-lifecycle-b1-20261212` and are not
matrix data. The fresh timing matrix is now complete in
`artifacts/results/juice-timing-rerun-20261212`: 60/60 records and checkpoints,
12 per condition; all run statuses, injected-fault validations, independent
oracles, and resets passed. Its 48 AI calls returned `diagnosed`; 12 B1 rows
made no AI call. All 60 rows use Java 27.0.1.1+4-22, Chrome 158.0.8127.108,
and ChromeDriver 158.0.8127.88. Token use was 3,252,805 input and 9,546 output;
the API cost field is blank. The 48 AI diagnosis labels were 24 `TIMING`, 23
`ENVIRONMENT_FAILURE`, and 1 `LOCATOR_DRIFT`; 24 records executed recovery.

Separately, `artifacts/results/juice-matrix-complete-20261211` still has three
unresolved cells: `B2|90|PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001|1-3`.
Repeat 1 is `INCOMPLETE` because hidden fault validation reported that the
injected empty-result state was absent; repeats 2 and 3 have no record. The
fresh timing-only matrix does not replace or re-run all 360 study entries, so
the previous combined analysis must be regenerated before making updated
timing claims. No historical run directory has been edited or deleted.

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

1. Reconcile the API-affected cells. The original 167 HTTP-429 diagnosis
   failures were 144 PetClinic and 23 Juice Shop. In the later result folders,
   all 144 PetClinic AI cells were re-executed successfully; 21 Juice Shop
   cells were re-executed, but three B2/90 Apple-regression repeats remain
   unresolved (one incomplete, two absent). The separate 60-entry clean Juice
   Shop timing rerun is complete. The current re-run artifacts do not represent
   a fresh, complete 360-entry matrix; regenerate the analysis only after the
   accepted cells and dataset composition are settled.
2. Redesign scenarios so conditions can differ: the PetClinic locator scenario
   passes in every condition with no recovery, and three scenarios fail by design.
3. Re-examine the confidence threshold on matched outputs after (1)-(2); AI
   confidence is near-saturated, so thresholds of 60-90% are not distinguishable
   on the current data.
4. Reconcile the 4 records with Java runtime 26.0.2.1+1-7 versus manifest 27.0.1.1+4-22.
5. Create a versioned public archive of the 360 records and supplement.

The original 360 matrix execution and its 11 December analysis completed, but
the 12 December timing correction supersedes its timing claims. Updated
analysis, the remaining Juice Shop regression cells, scenario design, and
archive publication remain open.
