# Research paper correction register

**Audit date:** 11 December 2026
**Paper audited:** `artifacts/final-paper-2026-12-09.docx`
**Status (updated 11 December 2026):** Corrected 360-run records were audited and analyzed, and the paper was reconciled as `artifacts/final-paper-2026-12-11.docx` (see "Reconciliation status" below). The audit table below records the findings against the superseded 2026-12-09 paper.

## Current reconciliation required — 12 December 2026

The 11 December manuscript and analysis are superseded for final results. A
new accepted 360-record dataset was assembled at
`artifacts/results/assembled-final-360-20261212-v2/` and analyzed in
`artifacts/comparison-matrix-analysis-v3-final-20261212.json`; the sanitized
run-level supplement is
`artifacts/comparison-matrix-supplement-v3-final-20261212.csv`. The new primary
oracle totals are 179 PASS, 180 FAIL, and 1 UNKNOWN. All 288 AI-condition
records have diagnoses; 131 recoveries and zero false heals are recorded.
Paired analysis is Cochran's Q=4.0 (df=4, p=0.40600585) and ten exact
McNemar comparisons with Holm-adjusted p=1.0. See the analysis artifact for
condition, application, and diagnosis-category details.

**Reconciled 12 December 2026:** the manuscript was rewritten from the final
analysis as `artifacts/final-paper-2026-12-12.docx`; the 2026-12-09 and
2026-12-11 papers are superseded and must not be cited. All headline numbers
in it (oracle totals, per-condition and per-application tables, recovery
decision table, McNemar/Cochran, matched threshold table, diagnosis accuracy,
provenance 139 original / 161 re-run / 60 timing re-run) were recomputed
independently from the supplement CSV and match the analysis artifact. It
discloses the HTTP 429 outage and re-run, the stale-frontend contamination of
all 120 earlier timing records and their exclusion, the INCOMPLETE retries, the
three Java 26 rows (with the sensitivity analysis), the single oracle UNKNOWN
and the 120 negative-scenario records where recovery was permitted but no
recovery callback exists. No threshold or sample-size decision is made. Still
open for submission: the evidence payload has not been re-inspected against
the manuscript's description; the Healenium 77% primary source is unverified;
the manuscript was not rendered visually (no LibreOffice available here);
actual API cost is not recorded and must come from the provider dashboard.

**Claim softening, 12 December 2026 (same file, regenerated):** after the
evaluator review the manuscript is framed explicitly as an exploratory pilot
that is not a clean confirmatory matrix (subtitle, abstract, research
questions, conclusion). Removed or weakened: "no published approach combines
all five components" (now "not aware of", no systematic review); the blanket
statement that approaches lack an independent oracle (now "common to the
approaches reviewed"); the "feasibility and safety study" label (now
feasibility only, no safety, superiority or generalisability claim); RQ1
renamed "false-heal observation"; the "consistent with being safer than
Malhotra's 26%" sentence (now "not evidence", different benchmark); the
Malhotra figure as "empirical reference" (now context only, not a baseline);
"failed closed" (now one observation, not a tested property); "confidence
tracked correctness" (now a descriptive association). The official title
(contains "Safe Recovery") is unchanged. Raw records and numbers are
unchanged. Pre-edit copies: `gen-paper-v6.pre-soften.js` and
`final-paper-2026-12-12.before-soften.docx` (scratchpad).

| Paper item | Evidence found | Required correction before submission |
|---|---|---|
| B1 rules-only baseline | Legacy v1 B1 records are not valid evidence for a rules-only comparison. Corrected v3 records exist for all B1 matrix entries in both application datasets. | Verify all 72 corrected B1 records have `diagnosis.method=RULES`, a recorded B1 rule ID and `apiUsage.attempted=false`; then report those audited results. |
| Hard-stop setting | Corrected v3 records persist the policy-active and hard-stop-event values separately. | Reconcile the paper's description and counts against all corrected records; do not treat `-HardStop $false` as disabling the policy gate. |
| Fault validation versus workflow oracle | Corrected v3 records provide separate `faultValidation` and post-decision `oracle` fields. | Report those measures separately. Do not count fault activation as successful recovery. |
| Oracle outcome definitions | The manuscript defines `FAIL` as a correctly detected regression and `UNKNOWN` as a blocked recovery. Those are agent/decision states, not the independent oracle's application-state result. | Define oracle PASS/FAIL/UNKNOWN from the independent application postcondition. Report diagnosis correctness, recovery permission and abstention as separate measures. |
| Evidence payload | Corrected v3 records and evidence directories are available for the 360 runs. | Confirm payload contents and model input rules against actual saved diagnosis inputs before describing them in the manuscript. |
| Repeated-measures statistics | The paper currently reports an ordinary chi-square comparison although each scenario/repeat is paired across five conditions and thresholds. | Use the corrected paired analysis: Cochran's Q across conditions and exact paired McNemar comparisons with Holm correction; recompute from fresh records. |
| Scenario coverage | The executed map is six cases: three Juice Shop and three PetClinic scenarios across locator drift, timing, environment failure and regression. | State this exact case mix and limit generalization claims because there are only six scenario families. |
| Reported result totals | The paper's earlier totals are stale. Corrected oracle totals are 172 PASS, 180 FAIL and 8 UNKNOWN across 360 runs (Juice Shop: 112/60/8; PetClinic: 60/120/0). | Run the analysis, then reconcile every abstract, table, results paragraph and conclusion to the analyzed dataset. Preserve the distinction between run `PASSED` and oracle outcome. |
| Full dataset supplement | Corrected 360 source records exist; a retrievable, sanitized supplement has not yet been verified. | Generate/export the accepted 360-row dataset and analysis output; inspect for secrets and reconcile row counts before citing its location. |
| Healenium statistic and novelty | The manuscript attributes a 77% false-healing figure directly to Healenium and states that no prior published approach combines all five components. | Verify the statistic's original source/measurement context and attribute it precisely. Narrow the novelty sentence to the documented literature-search scope unless a reproducible search supports a broader claim. |

## Reconciliation status — 11 December 2026

The manuscript was rewritten from the audited corrected analysis as `artifacts/final-paper-2026-12-11.docx` (the 2026-12-09 paper is superseded and must not be cited). Status of the items above:

| Item | Status |
|---|---|
| B1 rules-only baseline | Done: the analyzer enforces `diagnosis.method=RULES`, a B1 rule ID and `apiUsage.attempted=false` for every B1 record; results reported. |
| Hard-stop setting | Done: policy-active and hard-stop-event provenance enforced per condition; reported as provenance, not as an outcome. |
| Fault validation vs oracle | Done: fault activation is required to pass for inclusion and is not counted as recovery. |
| Oracle definitions | Done: PASS/FAIL/UNKNOWN defined from the independent application state; diagnosis, recovery permission and abstention reported separately. |
| Repeated-measures statistics | Done: Cochran's Q and ten exact McNemar tests with Holm correction replace the chi-square and power analysis (withdrawn). |
| Scenario coverage | Done: exact six-case mix stated; generalization claims limited. |
| Reported result totals | Done: 172 / 180 / 8; run `PASSED` kept distinct from oracle PASS. |
| Supplement | Partly done: sanitized CSV generated, 360 rows, no secret-like content found; no public retrievable archive yet. |
| Evidence payload | **Open:** saved diagnosis inputs were not re-inspected against the manuscript's description of model input rules. |
| Healenium 77% and novelty | **Open:** wording narrowed to a benchmark-specific figure and "to our knowledge"; the primary source of the 77% figure is still to be verified. |

Update later on 11 December: the undiagnosed-records cause was traced to AI-provider HTTP 429 and the paper text was revised accordingly (it no longer calls this an input-completeness guard decision). New findings reported in the paper that were not in the earlier register: all 101 recoveries are on Juice Shop (none on PetClinic); 167 of 288 AI-condition records ended in `candidate-input-incomplete`; AI confidence is near-saturated; AI diagnosis accuracy is 33.9% against 80.0% for rules-only B1; 4 records carry a different Java runtime build. Pre-release content checks: no figure in the paper comes from superseded v1 data except where explicitly labelled as withdrawn.

## Approval and data boundary

The completed six-case matrix used three Juice Shop scenarios (locator drift, timing, regression) and three PetClinic scenarios (locator drift, service outage, regression). It covers all four categories across the matrix, but not all four separately within each application. This is execution evidence, not a claim that all applications received every fault category.

The old v1 records remain unchanged as historical evidence. The revised analyzer accepts only complete `pilot-execution-v3` records and rejects the old records for corrected-result analysis. The 360 corrected records are in `artifacts/results/juice-matrix-corrected-20261209` and `artifacts/results/petclinic-matrix-180-20261211-run`.

## Correction draft prepared — 9 December 2026 (pre-matrix snapshot)

A separate working draft is saved at `artifacts/final-paper-correction-draft-2026-12-09.docx`; the source paper remains unchanged. The draft:

- removes unsupported result claims from the abstract and conclusion;
- marks the legacy result section/tables as not valid for the corrected comparison;
- separates application-oracle outcomes from agent diagnosis and abstention;
- corrects the four risk-factor names and B1/B2 safety-condition descriptions;
- replaces the earlier 1,440-run claim with the 360-record supervisor-recommended exploratory plan;
- replaces the old chi-square/power claims with the corrected paired-analysis plan;
- records the six-scenario Juice Shop + PetClinic set used by the completed matrix;
- corrects the Healenium 77% description, with the cited benchmark distinguishing silent selector matches from repair attempts; and
- records the Java 21 target versus Java 27 runtime distinction.

**Execution configuration:** the ignored local `config/ai.properties` is aligned to the selected `gpt-6.1-terra` setting; the API key was preserved locally and the file remains Git-ignored. No API call was made to check the model.

The draft was rendered through installed Microsoft Word and visually checked across all 16 pages. It remains a correction draft, not a final submission paper. The corrected 360-run dataset has since completed; full analysis, final threshold selection, final manuscript reconciliation, and retrievable supplement verification remain pending.

## Post-matrix evidence update — 11 December 2026

The accepted corrected matrix folders are `artifacts/results/juice-matrix-corrected-20261209` and `artifacts/results/petclinic-matrix-180-20261211-run`. Audit found 180 `pilot-execution-v3` records in each folder, for 360 total. Every record has `status=PASSED` and `reset.verified=true`. Oracle outcomes total 172 PASS, 180 FAIL and 8 UNKNOWN (Juice Shop: 112/60/8; PetClinic: 60/120/0).

The raw matrix count and lifecycle gates are complete. The analyzer, repeated-measures statistics, false-healing calculation, sanitized supplement, and paper tables/conclusions still require execution and reconciliation against these exact records. Do not use `status=PASSED` as a synonym for oracle PASS or successful healing.
