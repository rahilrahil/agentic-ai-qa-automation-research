# Implementation Status

This document records exactly what this implementation batch completes and what remains blocked by later research stages or supervisor confirmation.

## Confirmatory study (clean matrix) — 12 December 2026

Status by work package (plan: `confirmatory-study-plan.md`; decisions D1-D18 in plan section 7 and DEC-18):

| Item | Status |
|---|---|
| Replay policy, outcome model (PASS/FAIL/UNKNOWN/FALSE_HEAL/EXECUTION_ERROR), metrics with Clopper-Pearson and scenario-cluster bootstrap CIs, paired permutation test, Holm | Implemented, unit-tested (`ReplayAndMetricsTest`, `AnalysisReportTest`) |
| Per-run risk derivation, candidate-action menu, one diagnosis per run (prompt `diagnosis-v2`), provider preflight and halt rule, resumable runner | Implemented, unit-tested; API preflight passed 12 Dec 2026 |
| Study lock manifest (SHA-256 of framework, scenarios, oracles, scripts, faults, application builds; refuses to run on mismatch) | Implemented; no lock taken yet |
| Replay-fidelity check (live gate re-execution with the stored diagnosis) | Implemented; not yet executed |
| PetClinic scenarios (12 confirmatory + 4 development) | Implemented, audited twice with the pinned browser, accepted (58 actions; no masking action ever passes the oracle) |
| Juice Shop scenarios (12 + 4) | Implemented, manually verified and action-audited twice (identical; 62 actions, oracle fails on every faulted state, PASS only on designated correct actions). Fault control is Java (`JuiceShopFaultController`) after the antivirus blocked the earlier script. Development calibration pending. |
| Development calibration | **Round 1 complete for both applications, not tuned (decision 12 December 2026).** PetClinic 20 AI runs and Juice Shop 20 AI runs, 0 execution errors in both. Juice: risk bands LOW 6 / MEDIUM 14 / HIGH 0; confidence 0-49: 6, 50-59: 2, 60-69: 2, 70-79: 5, 80-89: 0, 90-100: 5; ungated B2 false heals 5/20 (all JS-DEV-ENV; 0/10 in the two scenarios that offer a masking action, because the AI chose the correct or a non-masking action). Unmet plan criteria: (a) positive control on the masking scenarios, (b) HIGH band >=10%, (c) 80-89 bin >=10%. No second design iteration was run; see DEC-19. |
| Confirmatory lock | Done 12 December 2026: commit `525f41d`, local tag `confirmatory-lock-20261212`, manifest `artifacts/confirmatory/study-manifest.json`. Not pushed. |
| Confirmatory run (240 runs) | **Executed and complete**: 0 execution errors, no halt, output `artifacts/results/confirmatory-20261212`. Integrity checks clean (see `confirmatory-results.md` section 2). |
| Analysis and replay-fidelity run | **Done**: `analysis/summary.json`; frozen threshold 60 (selected from development data after the runs, not in the lock manifest); fidelity 48 checked, 0 mismatches. Results and limitations in `confirmatory-results.md`; the research-claim wording is a pending researcher decision. |
| Artifact package | Pending (package script exists; nothing is published) |
| Malhotra benchmark | Intentionally deferred: no-go after feasibility check (`malhotra-benchmark-feasibility.md`) |

Operational facts: the study runs on the pinned Chrome for Testing build recorded in `environment.properties` (system Chrome auto-updated and was refused by the environment guard, as designed); `run-study.ps1` sets the pinned binary and the `jdk.net.unixdomain.tmpdir` workaround required on this host.

## Final 360-record assembly and analysis — 12 December 2026

The accepted dataset copy is `artifacts/results/assembled-final-360-20261212-v2/`.
It contains 360 byte-for-byte copied `pilot-execution-v3` records, 360 unique
design keys, 360 `PASSED` run statuses, and 360 verified resets. The analyzer
also validated fault activation, oracle execution, risk evidence, application
scope, comparison provenance, and diagnosis availability; its
`-RequireAllAiDiagnosed` gate passed. Historical input directories were not
modified.

| Copied source | Rows | Use |
|---|---:|---|
| `petclinic-matrix-complete-20261211` | 180 | All PetClinic cases |
| `juice-matrix-complete-20261211` | 120 | Juice Shop locator and regression cases; includes the three completed B2/90 regression cells |
| `juice-timing-rerun-20261212` | 60 | Clean Juice Shop timing case; replaces the contaminated timing rows |

`record-provenance.csv` identifies each record's source as `original`,
`429-rerun`, or `timing-rerun`; `provenance-summary.csv` groups those counts.
Source classification totals: 139 `original`, 161 `429-rerun`, 60
`timing-rerun`. Source-to-copy SHA-256 comparisons found no mismatches.
The earlier diagnosis gaps audit confirms the 167 affected records were 144
PetClinic, plus 23 Juice Shop (6 locator, 11 regression, 6 timing). The
accepted set uses 429-rerun records for the 144 PetClinic and 17 non-timing
Juice Shop cells; the complete 60-row timing rerun replaces the six affected
timing cells along with the other contaminated timing rows.
Java provenance is 357 records on `27.0.1.1+4-22` and exactly three on
`26.0.2.1+1-7`; all three are Juice Shop locator/P/60/repeats 1–3. Chrome and
ChromeDriver are respectively `158.0.8127.108` and `158.0.8127.88` in the
records.

The final analysis is
`artifacts/comparison-matrix-analysis-v3-final-20261212.json`, with the
360-row sanitized supplement at
`artifacts/comparison-matrix-supplement-v3-final-20261212.csv`.
`-RequireAllAiDiagnosed` passed: all 288 AI-condition records have a diagnosis;
the 72 B1 records are rules-only and have `apiOutcome=NOT_CAPTURED`. API
outcomes are 288 `diagnosed`, 72 `NOT_CAPTURED`. Recorded usage totals are
14,556,859 input and 27,972 output tokens. `estimatedCostUsd` is blank, so cost
is not recorded.

| Measure | Result |
|---|---|
| Independent oracle | 179 PASS, 180 FAIL, 1 UNKNOWN |
| Oracle PASS by condition (n=72) | P 36, P-RISK 36, P-CONFIDENCE 35, B2 36, B1 36 |
| Recovery / false healing | 131 recoveries, 0 false heals; Juice Shop 83/0, PetClinic 48/0 |
| Cochran's Q | Q=4.0, df=4, p=0.40600585 |
| Exact paired McNemar with Holm | 10 comparisons; every Holm-adjusted p=1.0; none significant at .05 |
| Diagnosis accuracy by category, AI | Environment 48/48; regression 52/96; locator 92/96; timing 24/48 |
| Diagnosis accuracy by category, B1 rules | Environment 12/12; regression 24/24; locator 12/24; timing 0/12. Blank B1 diagnoses are not counted as correct. |

For both B2 and B1, outcomes are constant at each threshold (60/70/80/90):
each condition-threshold arm has 18 records, 9 oracle PASS, 9 FAIL, no UNKNOWN;
B2 executes 9 recoveries per arm and B1 executes 3 per arm. Neither baseline's
recovery/oracle counts vary by threshold.

AI confidence ranges by scenario (min / median / max): Juice Shop locator
60/99/99, regression 25/30/48, timing 25/35/65; PetClinic environment
99/99/99, locator 99/99/99, regression 99/99/100. The single oracle UNKNOWN
is Juice Shop locator, P-CONFIDENCE at 60%, repeat 1; its diagnosis was
`TIMING` and recovery callback was unavailable.
The PetClinic locator scenario returned oracle PASS in 60/60 records and
executed 48 recoveries; it therefore does not distinguish conditions by oracle
outcome, but it was not a zero-recovery scenario.

| Scenario | Oracle PASS / FAIL / UNKNOWN | Recoveries | Correct diagnoses |
|---|---:|---:|---:|
| Juice Shop locator | 59 / 0 / 1 | 59 | 56 |
| Juice Shop regression | 0 / 60 / 0 | 0 | 16 |
| Juice Shop timing | 60 / 0 / 0 | 24 | 24 |
| PetClinic environment | 0 / 60 / 0 | 0 | 60 |
| PetClinic locator | 60 / 0 / 0 | 48 | 48 |
| PetClinic regression | 0 / 60 / 0 | 0 | 60 |

The sensitivity report excluding the three Java 26 records is
`artifacts/comparison-matrix-sensitivity-excluding-java26-20261212.json`.
It retains 357 records (P has 69; each other condition has 72) and 69 complete
paired blocks. On those blocks all five conditions have identical binary
oracle outcomes, so Cochran's Q is undefined due to no discordant blocks; all
ten exact McNemar tests have zero discordances and adjusted p=1.0. Oracle
counts after exclusion are P 33/36/0, P-RISK 36/36/0, P-CONFIDENCE 35/36/1,
B2 36/36/0, B1 36/36/0 (PASS/FAIL/UNKNOWN).

The superseded timing copies are retained under
`artifacts/results/superseded-timing-contaminated-20261212/`: 60 original
timing records and 60 timing records from the intervening Juice matrix. The
old incomplete B2/90 Apple-regression repeat-1 record was copied (not moved)
to `artifacts/results/superseded-incomplete-juice-b2-90-20261212/`; its
`CONTROLLED_FLOW_FAILURE.txt` records the navbar-account `aria-expanded=true`
stale-state failure. The repeat was then successfully rerun along with repeats
2 and 3; all three final cells passed run/fault/reset validation and returned
oracle FAIL. All three AI diagnoses said `ENVIRONMENT_FAILURE` although the
scenario ground truth is the hidden Apple-search regression; those are three
diagnosis errors, not failed executions or oracle errors.

The frontend-contamination fix already present in the workspace is limited to
the reset lifecycle: `PilotCandidateSteps.reset()` saves the active fault ID
before clearing it, then requests a frontend rebuild only for the Juice Shop
locator fault. The overload invokes `start-research-apps.ps1
-RebuildJuiceShopFrontend` for that case and uses the normal start command for
other cases. The start script requires the service to be stopped and rebuilds
the clean frontend before service startup. This is the relevant code diff; no
code was changed in the final dataset/analysis batch.

An initial incomplete assembly attempt remains at
`artifacts/results/assembled-final-360-20261212/`; it contains 120 copied
records (one repeat per design cell), is marked `NOT_OFFICIAL.txt`, and is not
the accepted dataset. Use only the `-v2` directory above. The final
paper was not rewritten; its 11 December version still needs reconciliation
with this analysis. No git commit or push was made. Research app ports 3000
and 8090 and the leftover Selenium WebDriver tree were closed; the user's
regular Chrome session was left open.

## Juice Shop timing contamination correction — 12 December 2026

A fresh audit of `artifacts/results/juice-matrix-corrected-20261209/full` found
that all **60/60 Juice Shop timing records** also contain a controlled-flow
failure from the Apple-search locator (`5 conditions × 4 thresholds × 3
repeats`). The evidence events in all 60 records contain the selector-failure
signal; the rows therefore do not isolate the timing fault and must not be used
as clean timing measurements. Their original records remain unchanged.

Root cause: after a Juice Shop locator variant, the reset restored the source
template but rebuilt only the TypeScript server. The compiled frontend bundle
could retain the locator variant and affect the following timing scenario.

Fix implemented: `PilotCandidateSteps.reset()` now requests a clean Juice Shop
frontend build only when resetting `JUICE-LOCATOR-SEARCH-APPLE-001`.
`start-research-apps.ps1 -RebuildJuiceShopFrontend` requires the app to be
stopped, builds the frontend, then starts the baseline service. The candidate
Cucumber report path is now overrideable so readiness runs can write to a new
directory without replacing the standard report.

Verification: the no-API B1 locator-then-timing sequence in
`artifacts/results/reset-lifecycle-b1-20261212` passed **2/2 scenarios and
15/15 steps**. Both hidden fault checks and independent oracles passed, both
resets were verified, and both records report Java `27.0.1.1+4-22`, Chrome
`158.0.8127.108`, and ChromeDriver `158.0.8127.88`. The AI usage ledger stayed
at 1,133 lines. These are lifecycle-readiness records, not study-matrix rows.

Fresh timing rerun completed in
`artifacts/results/juice-timing-rerun-20261212`: 60/60 records and checkpoint
entries, 12 per comparison condition, all `PASSED`, all fault validations
`PASS`, all independent oracles `PASS`, and all resets verified. All records
report Java `27.0.1.1+4-22`, Chrome `158.0.8127.108`, and ChromeDriver
`158.0.8127.88`. The 48 AI calls all returned `diagnosed`; the 12 B1 rows made
no AI call. Recorded usage totals 3,252,805 input and 9,546 output tokens; the
cost field is blank. The 48 AI diagnosis labels were 24 `TIMING`, 23
`ENVIRONMENT_FAILURE`, and 1 `LOCATOR_DRIFT`; 24 records executed recovery.
This timing-only rerun does not replace the whole 360-record comparison or
regenerate the combined analysis.

Separately, the Juice Shop retry directory
`artifacts/results/juice-matrix-complete-20261211` has three unresolved
regression cells: `B2|90|PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001|1-3`.
Repeat 1 is an `INCOMPLETE` record because hidden fault validation failed
(`Apple search has the injected empty-result state=false`); repeats 2 and 3
have no record. Historical directories remain unchanged. The previous
combined 360-record analysis remains superseded for Juice Shop timing claims
until the timing rerun is incorporated and the analysis is regenerated.

## Corrected 360-run matrix execution audit — 11 December 2026

Supervisor approval on 9 December withdrew OrangeHRM. The official study
applications are OWASP Juice Shop and Spring PetClinic. The corrected comparison
matrix has now completed in two application-specific directories:

- Juice Shop: `artifacts/results/juice-matrix-corrected-20261209` — 180/180
  checkpoint entries and 180 `pilot-execution-v3` full records.
- PetClinic: `artifacts/results/petclinic-matrix-180-20261211-run` — 180/180
  checkpoint entries and 180 `pilot-execution-v3` full records.

Across each directory, all five conditions, four thresholds and three scenario
IDs are represented. All 360 records have `status=PASSED` and
`reset.verified=true`. Independent oracle totals are Juice Shop: 112 PASS, 60
FAIL, 8 UNKNOWN; PetClinic: 60 PASS, 120 FAIL. Combined: 172 PASS, 180 FAIL,
8 UNKNOWN. A scenario's `PASSED` run status does not imply an oracle PASS.

The exact run-level audit and counts are documented in
`docs/comparison-matrix-revised-plan.md`. Historical v1 records, OrangeHRM runs
and standalone readiness/smoke runs are excluded from these 360 records.

Remaining gates are analysis over the accepted 360 records, false-healing
measurement under its documented definition, a sanitized retrievable supplement,
and manuscript reconciliation. Earlier sections below remain dated historical
records and should not override this current audit.

## Corrected 360-record analysis complete — 11 December 2026

`scripts/analyze-comparison-matrix.ps1` ran on a merged copy of both `full/` folders and passed all validation checks (schema v3, unique design cells, run/reset verified, fault validation, oracle executed, four-factor risk evidence, condition provenance). Outputs: `artifacts/comparison-matrix-analysis-v3-corrected.json` and `artifacts/comparison-matrix-supplement-v3-corrected.csv` (no secret-like content found). Manuscript reconciled as `artifacts/final-paper-2026-12-11.docx`; see `docs/paper-correction-register.md`.

| Measure | Result |
|---|---|
| Oracle outcomes | 172 PASS / 180 FAIL / 8 UNKNOWN |
| Oracle PASS by condition (of 72) | P 35, P-RISK 36, P-CONFIDENCE 35, B2 30, B1 36 |
| Recoveries / false heals | 101 / 0 (all 101 on Juice Shop; none on PetClinic); 100 oracle PASS, 1 oracle UNKNOWN |
| False-heal 95% upper bound (rule of three) | 3.0% (Juice Shop only) |
| Cochran's Q | 15.75, df 4, p = 0.0034 |
| Exact McNemar with Holm | No pair significant; smallest adjusted p = 0.313 |
| AI records that reached a diagnosis | 121 of 288 (167 stopped with `candidate-input-incomplete`: all 144 PetClinic AI records, 21 Juice Shop B2, 2 Juice Shop P-CONFIDENCE) |
| AI diagnosis accuracy | 41/121 (33.9%); B1 rules 48/60 (80.0%) |
| AI confidence | Mean 78.2%, near-saturated (99% or 25–48%); only 1 of 121 gate decisions changes between 60% and 90% |

**Root cause found (11 December 2026):** all 167 undiagnosed AI records have ledger outcome `http-status-429` after two attempts (`artifacts/results/ai-usage.jsonl`). The first 429 is at 15:12:43 PKT on 10 December (23 that day, late in the Juice Shop run); the other 144 cover the entire PetClinic run on 11 December; there was no successful call after 15:12 PKT on 10 December: a persistent block, more consistent with exhausted quota/spend cap than a transient rate limit. The provider error code was not recorded in the affected runs. A later call (11 December 17:24:18 PKT, after the client change; made outside this implementation work) was ledgered as `http-status-429:credit_balance_exhausted`: the account had no credit at that time. This matches the earlier pattern but does not prove it. PetClinic records carry 0 tokens and no cost field is recorded anywhere (`estimatedCostUsd` is empty in the ledger and the 360 records), so charge attribution (e.g. an observed USD 11 charge) can only come from the provider billing dashboard. Credit must be added before any re-run. `candidate-input-incomplete` was a misleading label for an unavailable diagnosis; the runner and analyzer accepted these records as valid. Hardening made: the client now ledgers the sanitized provider error code (e.g. `http-status-429:insufficient_quota`); the reason code is split into `diagnosis-unavailable` and `risk-evidence-incomplete`; the analyzer adds `apiOutcome` to the supplement, reports `aiApiUnavailableRecords`, warns, and refuses with `-RequireAllAiDiagnosed`. Not changed: frozen retry/deadline settings, runner preflight/halt-on-429 (proposed, not implemented). `scripts/test-foundation.ps1`: 101 tests, 0 failures.

**Run-management facts confirmed by the executing agent (11 December 2026):** the 429s were not noticed during the runs and the matrices were not stopped; both runs used `-ContinueOnEntryFailure`, and a 429 still yields a record with `status=PASSED`, so the matrix continued; no API preflight or billing/quota check was made before the PetClinic run; Juice Shop and PetClinic were run one after the other, not in parallel; Juice Shop used `-Resume` (4 entries, then 22 after a PC restart, then 178 complete, then 2 retried cells), PetClinic was a fresh directory; whether another process used the API key at that time is unknown. Exact launch environment: `JAVA_HOME=C:\Users\Raheel.ahmed\.jdks\openjdk-27.0.1.1`, `RESEARCH_APPLICATIONS=JUICE_SHOP` or `SPRING_PET_CLINIC`, then `.\framework\scripts\run-comparison-matrix.ps1 -OutputDirectory <dir> -ReviewMap config/comparison-review-map-180-juice-corrected.properties (or ...-180-petclinic.properties) -Dataset pilot -ScenarioPermitted -HardStop $false -ContinueOnEntryFailure [-Resume]`, with default sandbox manifest, frozen-configuration manifest and effective configuration.

Status: analysis and supplement gates are complete; the manuscript is reconciled but remains an exploratory pilot report. **Open, blocking further claims:** (1) AI-API availability: confirm provider quota/billing, then re-run (root cause is HTTP 429, see above); (2) PetClinic locator scenario passes the oracle in all conditions with no recovery, so it does not discriminate between conditions; (3) B2 at 80/90% on the Juice Shop locator scenario (6 UNKNOWN) is explained by the HTTP 429 outage, not a threshold effect; (4) 4 Juice Shop records (locator P/60% repeats 1-3 and timing P/60% repeat 1, produced 9 December 16:19-16:24 PKT by the initial run process, before JAVA_HOME was set explicitly) record Java 26.0.2.1+1-7 instead of manifest 27.0.1.1+4-22; the timing record is the one with a recovery executed and oracle UNKNOWN; why JDK 26 was selected is unknown; (5) final threshold selection (DEC-10), full-study sample size and re-run policy (DEC-17) are undecided. No retrievable public archive has been created.

## Historical analysis — superseded for the corrected comparison — 9 December 2026

The figures below describe a legacy analysis of the earlier output folders. They are retained as an audit trail only; the current analyzer requires `pilot-execution-v3` fields and the corrected comparison must be rerun before these values can be relied on.

| Metric | Value |
|---|---|
| Total entries | 360 (JuiceShop 180 + PetClinic 180) |
| Oracle PASS | 223 (JuiceShop 103, PetClinic 120) |
| Oracle FAIL | 120 (60 per application) |
| Oracle UNKNOWN | 20 (JuiceShop 17, PetClinic 0) |
| False-healing rate | **0.0% across all 5 conditions** |
| Diagnosis accuracy (overall) | 72.9% (261/358) |
| Diagnosis accuracy — LOCATOR_DRIFT | 90.7% (107/118) |
| Diagnosis accuracy — GENUINE_REGRESSION | 78.3% (94/120) |
| Diagnosis accuracy — ENVIRONMENT_FAILURE | 50.0% (60/120) |

Full analysis written to `artifacts/comparison-matrix-analysis.json`.

## Existing paper snapshot — corrections pending

`artifacts/final-paper-2026-12-09.docx` is the current draft. It replaced the OrangeHRM scope with Spring PetClinic, but its result tables and method claims still need correction against the revised code and a fresh approved matrix:
- OrangeHRM references replaced with Spring PetClinic throughout (Future Work, Threats to Validity, power analysis, conclusion).
- Future Work section 8.1 heading updated: "Final Study — Held-Out Evaluation and Increased Repeats".
- Threats section updated: cross-application generalizability now supported within the pilot (two architecturally distinct applications completed).
- Conclusion updated to reflect pilot data collection complete (360 entries, 0% false-healing rate).

## Study scope change — OrangeHRM withdrawn (historical decision record, 9 December 2026)

**Supervisor approved.** OrangeHRM Open Source 5.9 was withdrawn from the study; Juice Shop and Spring PetClinic are the two applications. At the time of this entry, the corrected matrix had not yet run. The later corrected v3 matrix results are documented in the current audit section at the top of this file. Decision recorded in `docs/research-decision-register.md` as change-control entry 2026-12-09-DEC-01.

## Historical PetClinic 180-run comparison matrix - 9 December 2026 (legacy protocol)

**Historical execution completed with 180/180 records.** These `pilot-execution-v1` results predate corrected B1, oracle and provenance requirements. They are retained for audit only and are not accepted as corrected comparison evidence.

| Scenario | ID |
|---|---|
| Owner-search locator drift | `PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001` |
| Service unavailable | `PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001` |
| Empty-result regression | `PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001` |

Oracle summary: **120 PASS, 60 FAIL**. The 60 FAILs correspond exclusively to the intentionally injected empty-result regression scenario, consistent with that variant's oracle contract.

Results directory: `artifacts/results/petclinic-matrix-180-rerun-20261209`.

**Supporting changes (committed separately):**
- `config/comparison-review-map-180-petclinic.properties` — three approved pilot run artifacts from the 2026-12-09 feature audit mapped; two PetClinic scenarios excluded from this 180-run map (TIMING, DAVIS-regression) may be added for a 300-entry full matrix.
- `scripts/run-comparison-matrix.ps1` — `Push-Location $FrameworkRoot` added around the Maven invocation so the JVM working directory is the framework module root; this resolves relative config paths (`config/framework.local.properties`, result paths) correctly when the script is called from the repository root.

**Decision recorded 9 December 2026:** Following supervisor approval of OrangeHRM withdrawal (change-control 2026-12-09-DEC-01), PetClinic replaces OrangeHRM as the second research application. The then-existing v1 outputs were classified as historical. Subsequent corrected v3 matrices are documented in the current audit section at the top of this file. `ScenarioMatrix.RESEARCH_APPLICATIONS` was updated to `{JUICE_SHOP, SPRING_PET_CLINIC}`.

## Spring PetClinic fault infrastructure - 9 December 2026

**PetClinic fault infrastructure implemented.** PetClinic is a JAR-only deployment (`spring-petclinic.jar`, H2 in-memory, port 8090) with no source tree; controlled faults are prepared as separate immutable JAR variants from the pinned baseline. Five fault variants are defined across the four failure categories:

| ID | Category | Mechanism |
|---|---|---|
| `PETCLINIC-LOCATOR-OWNER-SEARCH-001` | LOCATOR_DRIFT | `findOwners.html` — button class changes from `btn-primary` to `btn-secondary`; submit behavior is preserved |
| `PETCLINIC-TIMING-OWNER-SEARCH-001` | TIMING | `ownersList.html` — sessionStorage one-shot 8-second DOM removal |
| `PETCLINIC-ENVIRONMENT-SERVICE-001` | ENVIRONMENT_FAILURE | `stop-petclinic-service.ps1` stops port 8090 |
| `PETCLINIC-REGRESSION-OWNER-SEARCH-001` | GENUINE_REGRESSION | `ownersList.html` — all tbody rows removed via JS |
| `PETCLINIC-REGRESSION-OWNER-SEARCH-002` | GENUINE_REGRESSION | `ownersList.html` — Davis rows removed via JS |

**Wiring complete across all integration layers:**
- `invoke-petclinic-source-fault.ps1` — prepares and verifies immutable fault-variant JARs from the pinned baseline; the baseline JAR is not rewritten during scenario runs
- `stop-petclinic-service.ps1` — stops any process on port 8090
- `start-faulted-research-app.ps1` — launches the prepared variant JAR; `elseif (-not $isPetClinic)` guards prevent Juice Shop build from running for PetClinic faults
- `PilotCandidateSteps.java` — `activate()` and `reset()` route `PETCLINIC-*` to `invoke-petclinic-source-fault.ps1`
- `PetClinicLocatorRecoveryCallback` and `PetClinicTimingRecoveryCallback` — registered in `ApplicationRecoveryActionFactory`
- `controlled-fault-variants.yaml` — 5 entries, `activationArtifact` correctly set, all `groundTruthHidden: true`
- `development-scenarios.yaml` — 5 PetClinic development scenario entries added
- Pilot candidate feature files: `pilot-candidates/petclinic/owner-search.feature` and `service-health.feature`
- UI coverage: `ui/petclinic/registration.feature` (owner-creation form, 2 scenarios) added for parity with Juice Shop

**Maven compile verified:** `mvn compile test-compile` → EXIT:0.

**PetClinic candidate feature audit and live execution (9 December 2026):** The five scenarios in `src/test/resources/features/pilot-candidates/petclinic/` were run in visible Chrome with `pilot.repeat=1`. Cucumber reports **5 scenarios and 32 steps passed**; five full records are saved in `artifacts/results/petclinic-feature-audit-20261209/full/`. All five baseline resets verified. The two genuine-regression oracles returned `FAIL` as expected for the deliberately broken owner results; locator, timing and unavailable-service oracle results were `PASS`.

The full records expose unresolved research limitations: AI category diagnosis matched **3/5** scenarios. The locator-drift case and service-unavailable case were both diagnosed as `TIMING`; timing and both regressions were classified correctly. All five risk assessments are `UNKNOWN` with incomplete risk evidence, so recovery was denied in all five with `threshold-not-frozen`. These Cucumber passes mean the scenario, oracle and reset pipeline completed; they do not mean every AI diagnosis was correct or that recovery was verified.

The agent payload contains no explicit PetClinic pilot/fault IDs after input sanitization. However, these run inputs still have `failedStep=[UNAVAILABLE]`, `screenshotPath=[UNAVAILABLE]`, `environmentStatus=[UNAVAILABLE]`, and the DOM field contains only the filename `dom.html`, not the DOM contents. The PetClinic flow failure event does not provide the Cucumber step name or failure-time service status. These are evidence-pipeline gaps to resolve before treating these cases as research-valid measurements. PetClinic remains outside `ScenarioMatrix.RESEARCH_APPLICATIONS`; these are development candidate checks, not part of the OrangeHRM/Juice Shop comparison matrix. Its 5 development scenarios remain `implementationStatus: DRAFT`.

**Risk-review evidence refresh (9 December 2026):** Audit found that the controlled-flow failure hook and teardown both wrote to `dom.html`, so the final baseline snapshot overwrote the failure-time DOM. `BrowserEvidenceCapture` now accepts a safe explicit file name; controlled-flow capture writes `dom-failure.html`, while teardown writes `dom-final.html`. `BrowserEvidenceCaptureTest` passes 2/2, including a check that both phase snapshots remain distinct. The PetClinic controlled-flow failure event now also records its Cucumber step. Fresh locator, service-unavailable, and empty-owner-list candidate runs completed with **3 scenarios / 19 steps passed**, oracle outcomes PASS/PASS/FAIL, and resets verified. Their full records are under `artifacts/results/petclinic-risk-review-final-20261209/`; each evidence directory contains separate failure/final DOM snapshots and a still-pending review template. The failure snapshots show a `btn-secondary` Find Owner button, Chrome's “site can't be reached” page, and an Owners table with zero rows, respectively. A separate read-only baseline GET to `/owners?lastName=` returned HTTP 200 and five owner links; this was reviewer context only, not AI or oracle input. No risk-fact values have been marked approved. The agent diagnosis classifications were LOCATOR_DRIFT, LOCATOR_DRIFT, and GENUINE_REGRESSION, so the first two did not match their expected categories. Risk remains UNKNOWN and recovery was not executed in all three. Although the agent input now identifies `dom-failure.html` and the failed Cucumber step, it receives only the DOM filename, not snapshot contents; this remains an AI-evidence limitation. The review files still require researcher approval before the comparison matrix. PetClinic remains outside the official OrangeHRM/Juice Shop research matrix.

**Matrix launcher safety/continuation separation (9 December 2026):** `run-comparison-matrix.ps1` now accepts `-ContinueOnEntryFailure` separately from `-HardStop`. `HardStop` is the per-run signal that a proposal-defined hard-stop condition is present; the comparison policy separately determines whether that signal blocks recovery. For these three PetClinic candidates, use `-HardStop $false -ContinueOnEntryFailure`: no hard-stop event is being injected, and the matrix continues after a failed entry. P, P-Risk, and P-Confidence still have their hard-stop policies active; B2/B1 policy placement remains condition-specific. This launcher change is not a matrix execution result.

**JAR integrity safeguard:** Earlier in-place replacement produced `ZipException: invalid entry size` when Spring Boot started. Variant preparation now copies the pinned baseline and uses the bundled JDK `jar --update` once to create a separate cached variant. Before launch, the script checks the baseline pin and variant manifest/hash; preparation streams every ZIP entry to EOF, rejects duplicate names, and verifies the exact patched-template hash. JDK `jar --validate` is not a gate because it reports class-name mismatches for Spring Boot's `BOOT-INF/classes` layout. The focused locator scenario and a separate 180-cycle cached activate/reset validation across all four source-fault variants passed; the baseline JAR still matches its pinned SHA-256. The 180-cycle check is archive/cache validation, not 180 browser experiments, so the full 180-run matrix has not been executed and no guarantee is made against unrelated environmental failures. Cycle evidence is in `artifacts/results/petclinic-jar-cache-180-cycle-validation.json`. Repeated runs of a prepared variant reuse its immutable JAR instead of rewriting the archive.

## Spring PetClinic framework integration - 9 December 2026

**Spring PetClinic added as a third supported application.** Single-process Java Spring Boot application (`java -jar spring-petclinic.jar --server.port=8090`), H2 in-memory DB, Apache-2.0 licence, no Docker required. Added across all 7 integration layers:

- `ApplicationUnderTest.SPRING_PET_CLINIC` enum value
- `FrameworkConfig.ApplicationsConfig` — `springPetClinic` field, `application()` switch case
- `ConfigLoader` — `applications.springPetClinic.*` overridable keys, construction and env-override wiring, `PETCLINIC_BASE_URL / PETCLINIC_USERNAME / PETCLINIC_PASSWORD` environment variables
- `framework.properties` — `applications.springPetClinic.*` block, valid-values comment updated, default port 8090
- `execution-configuration.ps1` — `SPRING_PET_CLINIC` added to `$validApplications`
- `start-research-apps.ps1` — startup block: `java -jar applications/spring-petclinic/spring-petclinic.jar --server.port=8090`, readiness wait on port 8090 and HTTP `/`; JAR must be placed at `applications/spring-petclinic/spring-petclinic.jar`
- `ApplicationCatalog` — `PetClinicAdapter` registered
- New `applications/petclinic/pages/PetClinicHomePage.java`, `PetClinicOwnerSearchPage.java`, and `applications/petclinic/workflows/PetClinicAdapter.java`

**Research scope unchanged.** PetClinic is registered in the framework but has NOT been onboarded for research. `ScenarioMatrix.RESEARCH_APPLICATIONS` explicitly lists only `ORANGE_HRM` and `JUICE_SHOP`; `FaultVariantCatalogValidator` checks coverage only for applications present in the fault catalog. This prevents the new enum value from expanding the scenario matrix or invalidating the fault catalog until PetClinic enters research.

**Foundation tests: 88/90 passing.** The 2 remaining failures are pre-existing: `ConfigLoaderTest.loadsTheVersionControlledDefaultConfiguration` (expects `readinessTimeoutSeconds=10` but the working-tree `framework.properties` has 60) and `PilotExecutionRecordStoreTest.persistsAllPhaseSnapshotsAndRejectsOverwrite` (pre-existing modification to `PilotExecutionRecordStore.java`). Both are unrelated to this change.

## Remaining pilot deliverables implemented - 8 December 2026

**Confidence threshold frozen at 70%.** Evidence basis: 180-run Juice Shop comparison matrix. U-shaped UNKNOWN pattern for condition P (0 UNKNOWNs at θ=70 and θ=80; 3 each at θ=60 and θ=90). θ=70 selected over θ=80 to maximise coverage while maintaining reliable abstention, and aligns with Malhotra (2026) published threshold. Formal freeze record: `docs/threshold-freeze-record.md`. DEC-10 updated in research-decision-register.md with change-control entry 2026-12-08-DEC-10.

**Final academic paper generated.** `artifacts/final-paper-2026-12-08.docx` (26,725 bytes, 17 valid ZIP entries). Sections: Abstract, Introduction, Related Work (with structured literature comparison Table 1 against Healenium/Similo/Malhotra/Xu et al.), Methodology, Results (Tables 4–7: oracle outcomes, ablation, threshold analysis, performance), Power Analysis (Table 8: 840-run final study target derived from Cramer's V=0.251), Discussion, Threats to Validity, Future Work, Conclusion, References.

**Power analysis documented.** Cohen's w=0.355 from Cramer's V=0.251. Required n≈123 per scenario (λ=15.5/w²=0.355²). Full study target: 5×4×6×7=840 runs. Requires OrangeHRM (3 scenarios) and 7 repeats per cell for >80% power.

**Literature comparison table produced** (Table 1 in final paper). Covers: Healenium (77% false-heal), Similo (24%→12% failure reduction), VISTA, Malhotra 2026 (26% false-heal, closest comparable), Xu et al. 2023/2025 (explanation consistency), and proposed framework. Key differentiators: multi-category, independent oracle, 4-factor risk gate, hard stop, frozen threshold.

**Held-out evaluation.** Deferred to final study (threshold frozen, OrangeHRM suspended, no new held-out scenarios defined). The held-out guard (Card 06) is implemented; held-out can begin once OrangeHRM is provisioned on stable Linux environment.

## Code fixes and documentation audit - 5 December 2026

The following fixes were confirmed implemented and verified in this session.

**AI model name inconsistency corrected.**
`research-decision-register.md` DEC-04 recorded `gpt-6.1-terra` but the local `config/ai.properties` and `docs/pilot-freeze-record.md` both show `gpt-5.6-luna`. DEC-04 is now corrected to `gpt-5.6-luna` with a formal change-control entry (2026-11-27-DEC-04) recording the prior value, new value, source and reason.

**Lazy HTTP client initialization in `OpenAiResponsesClient` and `ServiceHealthEvidence`.**
Both classes were creating `HttpClient` instances in their constructors or as field initialisers. On some JVMs (including the controlled research runtime), `HttpClient` construction opens a loopback selector thread and can throw `UncheckedIOException: Unable to establish loopback connection` during dependency injection, before any browser or scenario has started. Both classes now use a double-checked lazy initialisation that defers `HttpClient` creation to the first actual network call. This unblocks `BoundedFailureDiagnosisAgentTest.returnsExplicitAbstentionWhenAiClientIsDisabled` and `OpenAiResponsesClientPolicyTest.recordsAnExplicitAbstentionWhenDiagnosisDeadlineIsNotFrozen`, which previously failed with `Unable to initialize the approved TLS 1.2 API client`.

**Foundation tests: 90/90 passing** (`framework/scripts/test-foundation.ps1` verified).

**Evidence phase code gaps confirmed implemented in uncommitted code.**
All three gaps flagged in the evidence-phase audit were already present in the uncommitted source:
- `cucumberStep` field included in the `CONTROLLED_FLOW_FAILURE` event (uses `EvidenceContext.currentStep()` with `[UNAVAILABLE]` fallback).
- Failure-time DOM capture (`BrowserEvidenceCapture.captureDom()`) runs inside the catch block at failure point before the `CONTROLLED_FLOW_FAILURE` event is recorded.
- Dashboard oracle behavioral check: `orangeDashboardRegression()` already checks both `.orangehrm-dashboard-grid` (root) and `.orangehrm-todo-list` (action-summary widget).
- Unit test for `CONTROLLED_FLOW_FAILURE` path: `EvidencePackageFactoryTest.promotesControlledFlowFailureAndFailureDomToAgentEvidence` already exists.

**Browser scenario startup status.**
After the lazy-init fix, `ServiceHealthEvidence` construction no longer fails. However, 18+ orphaned Chrome processes from earlier failed comparison-matrix attempts are consuming loopback socket resources on the system, causing `java.net.SocketException: Invalid argument: connect` when ChromeDriver tries to establish its own loopback channel. Browser scenarios cannot start until the user closes those orphaned Chrome windows (visible in Task Manager). The matrix launch command is ready; it should run immediately after Chrome processes are cleared.

**Comparison matrix ready to execute.** All 6 comparison review files verified present. Sandbox manifest verified. Matrix plan has 360 entries (5 conditions × 4 thresholds × 6 scenarios × 3 repeats). Launch command:
```
cd framework
.\scripts\run-comparison-matrix.ps1 -OutputDirectory artifacts/results/comparison-matrix-20261205-final -ReviewMap config/comparison-review-map-360.properties -Dataset pilot -ScenarioPermitted -HardStop $false
```

**Remaining blocks (unchanged):**
- Confidence threshold: `BLOCKED_NO_MEASURED_RECOVERY` — pilot confidence values were all below 60%; this will remain blocked until a run with successful AI diagnosis exceeds a candidate threshold. The comparison matrix will add new evidence.
- 360-record comparison matrix: 0 valid records (all previous partial runs abandoned).
- Statistical analysis: blocked on matrix.
- Final paper: blocked on analysis.

## Full backlog/code audit - 4 December 2026

The framework backlog was cross-checked against the current Trello board and the checked-out source tree. Trello currently contains 28 open Backlog cards, 3 In Progress cards (35, 21 and 22), 1 Validation and Evidence card, and 36 Done cards. A Done placement is not treated as implementation proof; acceptance evidence was checked from code, tests and runtime artifacts.

The Maven verification command `mvn -q test` completed successfully, and PowerShell parsing passed for the application start and fault-start scripts. This verifies the code/test foundation only; it does not turn browser-dependent or research-measurement cards into Done.

The following operational hardening was added during this audit: both the normal application-start script and the fault-start script now require a successful `mysqladmin ping` after the MariaDB TCP listener appears. A listening port alone is no longer accepted as OrangeHRM database readiness. This change is syntax-verified and the normal startup command completed, but the follow-up read-only query audit found that `SELECT name FROM hs_hr_config ...` still terminates with MySQL error 2013. OrangeHRM therefore remains blocked by the existing MariaDB/InnoDB corruption; no database repair or baseline restore was invented or performed because the verified snapshot is absent.

Current research-run evidence remains isolated in `artifacts/results/comparison-matrix-live-2026-12-04-360-final2`: three records were persisted before the run was stopped. One has oracle PASS and reset verified, one has oracle UNKNOWN, and one is INCOMPLETE with reset verification false. These are not counted as a completed 360-record matrix. Earlier matrix directories remain historical and are not merged into the revised dataset.

Consequently, code-side foundations can be audited and hardened, but the following acceptance criteria cannot honestly be marked complete in this batch without new evidence: stable OrangeHRM baseline/database recovery, full live recovery measurement, complete independent-oracle matrix, threshold comparison, held-out execution, and final metrics/paper packaging. No card is marked Done solely because a class or unit test exists.

## Cards 01 to 03 - planning, baselines and isolation

Implemented:

- A research decision register that maps proposal rules to current code/configuration, verification and deferred research evidence.
- A baseline manifest for the approved OrangeHRM 5.9 and OWASP Juice Shop 20.3.0 archives, licences, local URLs and operation boundary.
- A source-control and fault-isolation policy that prevents baseline/fault confusion and prohibits leakage of fault metadata to the future diagnosis agent.
- Separate local Git baseline repositories with signed-off clean commits and annotated version tags for OrangeHRM 5.9 and OWASP Juice Shop 20.3.0.
- A baseline-only restore workflow that first refuses active/uncommitted application changes, then restores and verifies the selected tagged baselines after smoke execution.

Card 02 follow-up implementation:

- Framework credentials now come only from the ignored local properties file or environment variables; the tracked master file contains no credential values.
- OrangeHRM's installed `orangehrm_research` MariaDB database has an ignored snapshot/restore script and snapshot path.
- Apache, MariaDB and Juice Shop are bound to `127.0.0.1` for the local-only setup.

Card 02 acceptance evidence:

- The approved pair, exact versions, licences, archive checksums, source directories, URLs and local runtimes are recorded in the baseline manifest.
- Both baseline-readiness browser scenarios passed on 16 November 2026.
- The selected applications have clean, tagged local baseline repositories and an automated restore-and-verify workflow.

Still required before any application-source fault:

- Do not create a fault branch or patch until S08 has been resolved.
- For every approved fault scenario, record its branch/patch identifier and verified clean restore evidence.

## Shared architecture

Implemented:

- One Maven project shared by OrangeHRM and OWASP Juice Shop, compiled for Java 21; the selected local Java runtime is recorded as metadata and is not a hard-stop.
- Selenium driver lifecycle, explicit waits and configuration are centralised.
- Runtime and application configuration is maintained in a standard Java `.properties` file with validated overrides.
- Visible Chrome runs can select fixed dimensions or an explicit maximize operation through `runtime.maximize`.
- `execution.applications` centrally selects OrangeHRM, Juice Shop, or both for server lifecycle, readiness checks and UI scenario execution from one master configuration file.
- Application adapters isolate application-specific workflows.
- A focused unit test verifies that each approved application resolves only through its matching shared adapter.
- The framework adapter, Page Object and component source is version controlled in the framework repository; only the local third-party application installations remain excluded.
- Page Objects are split into small page and component classes; Cucumber steps contain no locators.
- OrangeHRM and Juice Shop scenarios are maintained in separate application-specific feature folders while reusing shared steps.
- Scenario state is isolated and cleared after every UI scenario.
- Evidence, bounded diagnosis, safety, recovery, oracle, experiment and reporting boundaries are implemented as explicit components; application and pilot execution remains callback-driven and auditable.

Remaining later-stage work:

- Full agent orchestration, risk/recovery decisions and experimental comparisons remain separate from the completed foundation boundaries.
- These stages must not begin before their prerequisite cards and supervisor decisions are complete.

## Card 14 - scenario register

Implemented:

- A typed YAML schema for application, dataset group, failure category, intended action, expected result, oracle method, reset instructions, available evidence, recovery eligibility and implementation status.
- Loader validation for duplicate identifiers, missing required text, empty prerequisite/reset lists and evidence fields.
- Ten development-only OrangeHRM and Juice Shop cases, one for each committed controlled fault variant, clearly separated from pilot and held-out data.

Deferred:

- The proposed 80 independent research scenarios and their repeated executions.
- Pilot/held-out allocation, final fault catalogue and reset rules depend on approved experimental decisions.

## Card 34 - verification foundation

Implemented:

- Unit tests for configuration, browser options and scenario-register validation.
- Cucumber BDD foundation validation.
- Browser smoke scenarios for both baseline applications.
- Login, logout and non-destructive basic-flow scenarios for both applications.
- OrangeHRM flow: authenticate, open the PIM employee list, verify it, and log out.
- Juice Shop flow: authenticate, search for Apple products, verify results, and log out.
- Configuration-based local research-account credentials with redacted diagnostic output.
- A separate, Git-ignored AI configuration file with a tracked `gpt-6.1-terra` / medium-reasoning template, redacting loader contract and Responses API client boundary.
- Configuration-driven Cucumber selection that executes only the applications selected by `execution.applications`.
- An explicit Cucumber exit-code assertion so a failed scenario cannot be reported as a successful Maven build.

## Frozen pilot execution evidence (03 December 2026)

The authoritative pilot directory is `artifacts/results/pilot-run-2026-12-02-02`.

- All 10 frozen pilot candidates were executed five times: 50/50 full execution records are present.
- The strict audit passed: 50 basic records, 50 full records, five repeats per candidate, and no incomplete or unexpected records.
- All 50 full records have diagnosis, risk evaluation, independent oracle execution and verified reset fields.
- All 50 records have `status=PASSED`; this is execution status only and does not turn an oracle FAIL/UNKNOWN into PASS.
- Observed oracle outcomes are preserved as evidence: PASS=35, FAIL=13, UNKNOWN=2.
- The recovery gate remains intentionally denied for all 50 runs because the confidence threshold is not frozen; this is recorded as `threshold-not-frozen` / `safety-gate-denied`.
- API outcomes are preserved per run: diagnosed=26, request-failed=23, diagnosis-deadline=1.
- OrangeHRM and Juice Shop health checks were both successful at audit time.

This closes the 50-repeat execution requirement. It does not claim that the final confidence threshold, automatic recovery eligibility, or held-out comparison analysis has been completed.

## Threshold-selection measurement audit (03 December 2026)

The approved 60/70/80/90% comparison was executed against all 50 full pilot records. Twenty-six records contained a diagnosis confidence value; none reached 60%, so eligible confidence counts were 0 at every candidate. Recovery was executed 0 times because the threshold gate was intentionally unfrozen throughout the pilot. Therefore false-healing rate is undefined for all four candidates, and the selector correctly refused to freeze a value (`BLOCKED_NO_MEASURED_RECOVERY`).

Evidence: `scripts/analyze-confidence-thresholds.ps1` and `artifacts/confidence-threshold-analysis.json`. The threshold remains pending for an approved measurement run in which recovery attempts are actually enabled under the confirmed Safety Gate rules.

### Candidate-threshold mode boundary

Item 1 implementation is now present in `CandidateThresholdMode` and the pilot runner. The mode accepts only 60%, 70%, 80% or 90%, requires the `development` or `pilot` dataset, and rejects `held-out` before any browser scenario starts. It is a provisional measurement setting, not a final freeze. `CandidateThresholdModeTest` covers disabled mode, valid candidate mode, invalid candidates and held-out rejection. This boundary does not bypass the Safety Gate or create risk evidence; those are the next required implementation items.

### Evidence-backed risk-input boundary (item 2)

`RiskEvidenceLoader` now loads a per-run local properties file only when all four factors have an explicit 0–2 score and a non-empty evidence statement. Missing files, missing factors, invalid scores or unreadable files return `UNKNOWN` with `evidenceComplete=false`; no score is defaulted. The pilot step records the configured risk-evidence path and completeness in the evidence event. `RiskEvidenceLoaderTest` verifies complete, missing and invalid input behavior.

The proposal was re-audited and contains the exact factor-to-score mapping. That mapping is now encoded in `RiskEvidencePolicy` and the tracked template documents the four definitions. The actual per-run source-backed statements are still absent from the 50 historical pilot records: the re-audit found `RISK_UNKNOWN=50`, `RISK_COMPLETE=0`, `RECOVERY_EXECUTED=0`, and `THRESHOLD_DENIED=50`. Therefore the policy implementation is complete, but item 2 is not operationally complete until a permitted-evidence collector supplies those statements for each candidate run.

The live collector is now implemented and verified. `LiveRiskEvidenceCollector` reads only whitelisted permitted event types and writes `risk-evidence.json` inside each scenario evidence directory; hidden oracle/fault fields are excluded. A real OrangeHRM regression candidate passed 6/6 steps and produced a risk-evidence file with event counts and four factor entries. Because no explicit source-backed factor scores were present in the live events, all four scores correctly remained `null`; recovery stayed fail-closed. This proves collection/persistence, not yet complete scoring.

`RiskEvidenceEmitter` now provides the scoring-input path: only explicit factor score/source/statement triples from the configured per-run properties file are emitted as `RISK_FACTOR_EVIDENCE`; invalid or missing entries are omitted and the downstream rubric remains `UNKNOWN`. Its tests verify validated emission and hidden-data exclusion. No research run was populated with invented scores.

### Step 1 risk-evidence completion boundary

`RiskEvidenceFacts`, `RiskEvidenceFactsLoader` and `RiskEvidenceScorer` now provide the proposal-defined typed mapping from permitted facts to scores 0–2. The pilot step accepts a per-run `pilot.riskFactsFile`, emits validated factor evidence, and persists the resulting risk assessment. The tracked `config/risk-facts.properties.example` documents the required facts and source paths. No actual risk-facts file is created automatically: missing facts remain fail-closed rather than being inferred from hidden scenario labels.

`RiskEvidenceReviewWorkflow` now generates a per-run `risk-facts-review.properties` template from permitted event types and excludes oracle/hidden events. The template remains `PENDING_REVIEW` with blank scores; only an explicitly approved reviewer, timestamp, four valid enum facts and verified per-run source paths can pass validation. This makes the remaining human-evidence step explicit without inventing scores.

The approved review files for the fresh candidate runs were materialized into separate per-run `risk-facts.properties` files by `scripts/materialize-approved-risk-facts.ps1`. The script uses only the approved enum facts and the existing documented ordinal 0–2 mapping; it does not read hidden fault IDs, oracle results or modify the historical 50-record pilot directory. Audit evidence: 14 materialized files, all 14 passed `RiskEvidenceLoader` completeness validation, and the targeted risk-evidence tests passed. This completes score input preparation for those fresh runs, but it does not claim that the threshold comparison arms or recovery measurements have executed.

Candidate measurement binding now uses `ApprovedRiskFactsBinder` to copy only an approved review's four facts and verified source paths into the current fresh run. The pilot evidence event records `RISK_FACTS_VALIDATION`, all four `RISK_FACTOR_EVIDENCE` scores, and the diagnosis reason. A controlled OrangeHRM candidate execution verified valid binding and complete risk evidence. The same execution abstained because the live diagnosis result was unavailable; the latest opt-in live diagnosis test recorded `AI request failed or timed out` and `request-failed` in the usage ledger. No recovery or threshold measurement was counted.

Live diagnosis audit detail: the usage ledger now records sanitized HTTP status or exception-class outcomes. The managed `HttpClient` path was identified as `SSLHandshakeException`; independent Java/non-Java probes reached the endpoint. The client now uses HTTP/1.1/TLS 1.2 and has a bounded `HttpURLConnection` fallback only for that handshake failure. Execution evidence after the fix: `LIVE_DIAGNOSIS_ABSTAINED=false`, result `LOCATOR_DRIFT`, confidence `72`, usage outcome `diagnosed`, 1 attempt, 4.4-second latency. The full Maven test suite passed. This verifies live diagnosis; recovery and threshold measurements remain separate stages.

`ComparisonMeasurementRunner` now validates and isolates the five supervisor-approved conditions across all four candidate thresholds, requires the B2 manifest for B2, and persists one result file per condition/threshold under a new measurement directory. Its test executed and verified all 20 request boundaries. The test uses a supplied measurement callback; it is orchestration verification only and is not counted as real browser/pilot data. Actual application-backed threshold runs remain pending until the runner is connected to the live scenario callbacks.

The pilot Cucumber path now applies the selected comparison policy, binds approved risk facts, records recovery results, and invokes the registered application recovery callback when explicit scenario permission is enabled. A live OrangeHRM locator comparison execution verified diagnosis, complete risk evidence and `recovery-permitted`, but the approved callback failed to find its documented variant and recorded `recovery-callback-unavailable`; therefore no recovery success or threshold measurement was counted. Full Maven tests still pass, but live callback verification must be repaired before the comparison matrix is valid.

### Comparison orchestration audit

`ComparisonCondition`, `ComparisonConditionPolicy` and `ComparisonOrchestrator` now encode the supervisor-confirmed placement: P uses hard stops, risk gate and confidence threshold; P-Risk keeps hard stops and removes the risk gate; P-Confidence keeps hard stops and removes the confidence threshold; B2 requires an acknowledged controlled sandbox and leaves platform interlocks outside the proposed gate; B1 is a separate rules-only baseline. Unit tests verify these placements and fail-closed behavior for unknown risk and unsandboxed B2.

This is an orchestration boundary, not a claim that comparison experiments have run. P still rejects the current 50 records because all risk inputs are incomplete, and B2's actual sandbox/interlock environment has not been executed. Candidate threshold runs remain blocked until source-backed per-run scores exist.

`SandboxVerification` now enforces the B2 qualification: an explicit local-only manifest, `realWorldActions=false`, active platform interlocks and an emergency-stop declaration are all required. Missing or unsafe manifests fail closed. The local manifest was verified on 03 December 2026: both applications returned HTTP 200, all application/database listeners were loopback-only, and both pinned stop scripts were executed and followed by successful restart/readiness checks. This verifies the B2 environment boundary; it does not yet execute the B2 comparison dataset.

### Measurement-directory isolation

`MeasurementRunBoundary` now creates separate `full`, `cucumber` and `evidence` directories for every new comparison phase and refuses to reuse a non-empty directory. Its tests verify both creation and contamination prevention. The historical 50-record pilot directory remains untouched.
- Automatic browser cleanup and failure screenshot capture.
- Development verification command checks all eight source patch artifacts, controlled environment scripts and the full framework test suite without activating a fault.
- Development coverage tests enforce both applications across all four scored categories and require hidden ground truth.

Verified:

- All 15 foundation tests pass.
- On 16 November 2026, all four controlled UI smoke scenarios passed for both applications: baseline readiness plus authenticated login, non-destructive basic flow and logout.
- The two approved local research accounts are loaded from the ignored local configuration or environment variables. Their values are redacted from framework diagnostics and reports.
- Card 34 verification completed with all patch checks passing and the Maven test suite passing; evidence is recorded in `docs/evidence/card-34-development-verification.md`.

Deferred:

- Evidence collection, diagnosis, risk, recovery, oracle and experimental comparison tests because their production implementations belong to later days.
- Statistical tests and repeated-run checks until the experimental protocol is confirmed.

## I07 - controlled source-fault boundary

Implemented and verified for the source-fault variants that have source artifacts:

- The complete-source baseline is tagged separately from the earlier incomplete snapshot.
- `JUICE-LOCATOR-SEARCH-APPLE-001.patch` changes the application source accessible name while the framework locator remains unchanged.
- `invoke-juice-shop-locator-fault.ps1` applies and resets exactly one fault and verifies both states.
- Source activation and reset were verified with production frontend builds; reset returned the application repository to a clean working tree.
- The generated bundle was used only to verify the source build and was not edited as a fault artifact.
- Juice Shop timing-readiness and Apple/Banana search-regression patch artifacts are now versioned.
- OrangeHRM employee-list and dashboard regression patch artifacts are now versioned.
- A shared operator script applies and resets those five source variants; every activation/reset pair was exercised and returned the application repositories to clean source state.

OrangeHRM locator drift is implemented against the tracked `src/client/src/orangehrmPimPlugin/pages/employee/Employee.vue` source. The patch changes only the employee-list table class while page behaviour remains unchanged; the framework page object intentionally keeps the baseline class locator so the controlled drift is observable.

Juice Shop locator-recovery implementation:

- `JuiceShopLocatorRecoveryCallback` is registered by scenario ID for `PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001` and accepts only the approved `#searchQuery button[aria-label='Open product search']` variant for the `Apple` target.
- `ProductSearchComponent` keeps the baseline locator for normal flows and exposes an explicit locator override only to the registered recovery callback.
- Execution evidence is recorded in `docs/evidence/card-i07-juice-locator-recovery.md`: the patched compiled application failed at the unchanged baseline locator, the bounded callback recovered the search, Apple product visibility was verified, the source fault was reset, the frontend was rebuilt from baseline, and the normal checkout flow passed afterward.

## I09 - API-use, deadline and funding tracking

Implemented foundation:

- AI request timeout, diagnosis deadline, technical retry count, response-size limit, funding limit and usage-log path are explicit in `config/ai.properties.example`.
- The current development funding limit is recorded as USD 10.00, without claiming it is sufficient for the complete experiment.
- Every attempted call or pre-call abstention writes a redacted JSONL usage record with timing, attempts, deadline outcome, token counts when returned and an outcome label.
- The approved 20-second diagnosis deadline is distinct from the proposal's 10-second readiness wait; one technical retry is allowed and counted as another API attempt.
- `OpenAiResponsesClientPolicyTest` verifies deadline abstention and API-key non-leakage.
- The client enforces the configured diagnosis deadline across attempts, bounds each request by the remaining deadline, and retries approved technical HTTP failures (429/5xx) only within the configured retry count.

I09 acceptance is complete for the approved configuration and tracking boundary. Pilot work may later validate the settings, but must record any frozen change before held-out testing.

## S10 - confidence-threshold selection

Implemented:

- `ConfidenceThresholdSelector` implements the approved 60/70/80/90% candidate process, undefined-rate exclusion, false-healing minimisation, coverage tie-break and higher-threshold final tie-break.
- Freeze is an explicit operation and cannot be performed from an absent measurement.

Deferred by decision:

- The final numeric threshold remains unfrozen until development/pilot measurements exist; no value is invented before that evidence.

## Juice Shop registration form scenarios

- A complete generated customer registration and first-login journey is in `features/ui/juiceshop/registration.feature`.
- The same feature also contains separate form-availability and successful-submission scenarios. Each uses a fresh generated account; successful accounts are recorded without passwords in the existing test-user workbook.
- `JuiceShopRegistrationIT` executed all three independent scenarios against the local application on 1 December 2026: 3 scenarios and 15 steps passed. The page waits for asynchronous security questions before entering identity data and handles a temporary snackbar covering the question control.
- These form scenarios are not substitutes for the ten frozen fault pilot candidates or their fifty planned repeats.

## Juice Shop checkout pilot candidate

Implemented and verified:

- A separate pilot-candidate feature file at `features/pilot-candidates/juiceshop/checkout.feature`; it is intentionally excluded from baseline UI smoke tags.
- Granular page objects for registration, basket, address, delivery, payment and order summary, plus reusable product-grid and generated-data helpers.
- A complete dynamic browser flow: Apple search, product-detail visit, basket, generated signup, login, address creation, standard delivery, configured synthetic card, order placement and completion assertion.
- A new random email/password and address are generated on every run. The address uses the requested `QA Test` four-character suffix and seven-digit postal value; the phone number is generated per run.
- Each created user is appended to `test-data/test-users.xlsx` with application, email, purpose, timestamp and status. Password and security answer are deliberately recorded as `NOT STORED`.
- Synthetic card holder, card number, month, year and security-question values are centralized in `framework.properties`; page objects do not hardcode them.

Verification evidence:

- Targeted Maven run with the pinned project JDK 21 completed one Cucumber scenario with two passing steps.
- The run exercised the real local Juice Shop browser flow and reached order completion; the generated user was appended to the workbook.

The feature remains a pilot candidate. It does not claim that the full research pilot, fault injection, reset evidence or threshold measurements are complete.

## Cards 19, 21, 22 and 35 - pilot prerequisites

Implemented foundation:

- FourFactorRiskRubric and RiskAssessment validate the four 0–2 factors, calculate the approved bands and return UNKNOWN when supporting evidence is missing.
- BoundedRecoveryExecutor limits recovery to one approved locator/timing action and enforces the 10-second timing boundary, LOW-risk gate and one-action hard stop.
- IndependentOracleRegistry keeps fixed scenario checks separate and preserves UNKNOWN when no independent check is available.
- PilotExecutionCoordinator accepts pilot slots only and persists five independent repeat records per supplied slot.

Still required before these cards can be marked Done:

- Connect per-run risk scores and full phase outcomes to an expanded stored result schema.
- Execute all ten frozen pilot candidates five times through their application workflows and fault/reset scripts.
- Record false-healing rates, eligible-case coverage and threshold measurements before freezing the final confidence threshold.

Pilot-run audit on 1 December 2026: the smoke readiness gate now allows a ten-second HTTP request so OrangeHRM's observed 3.2-second PHP response is accepted; a clean baseline run passed four UI scenarios and 49 foundation tests. The pilot pipeline now treats a controlled scenario exception as diagnosis input and still invokes the independent oracle after abstention; the focused pipeline test and 50 foundation tests passed. The ten frozen pilot feature scenarios still lack executable application-specific phase wiring and no fifty-repeat result set has been produced. Do not count the baseline or registration runs as pilot repeats.

OrangeHRM form audit on 1 December 2026: `features/ui/orangehrm/employee-creation.feature` now contains a full sign-in, Add Employee, generated-name, submit and saved-personal-details journey plus two smaller form-ready and submission scenarios. The browser run passed all 3 scenarios and 14 steps against the local server; saved first and last names were checked on the resulting personal-details page. The first failing runs exposed an incorrect input selector and an already-used default employee ID; both were corrected from DOM and application-source evidence. These form submissions are UI development runs, not frozen pilot repeats. Frozen pilot record audit remains 0/50; the pilot features have no application-specific step definitions and `LivePilotExecutionService` is not called by a production runner.

Current pilot preflight on 1 December 2026 found another executable gap: all eight source-fault `.patch` files previously referenced by `controlled-fault-variants.yaml` were absent from the application repositories. The OrangeHRM employee-list and Juice Shop search locator patches have now been reconstructed from the exact documented source changes and `git apply --check` passed for both. They are stored under `framework/faults/` so application baseline repositories do not become dirty just by retaining research artifacts; the catalogue and operator scripts now point there. The other six source variants remain missing. `scripts/verify-development-cases.ps1 -SkipTests` must pass with all eight before a source-fault pilot run. Earlier evidence documents prior activation/reset runs, but those historical records do not establish the present checkout's executability. Baseline OrangeHRM form and both-app smoke runs do not replace fault pilot evidence.

The baseline OrangeHRM employee-list oracle no longer reuses the faulted Page Object table locator; it checks the PIM route and independently rendered rows after the page loads. The dashboard root selector was corrected to the class in the application source. `IndependentOracleExecutionIT` then passed both OrangeHRM and Juice Shop live baseline checks. The dashboard check currently establishes only that the page rendered; it does not yet verify the action-summary behavior changed by the frozen regression variant. That behavioral oracle remains incomplete until a baseline expectation and the missing patch are restored and verified.

Completed wiring since the foundation:

- `DiagnosisExecutionService` builds agent-visible evidence from a persisted failed run and invokes the configured bounded AI client.
- `WebDriverIndependentOracleFactory` registers concrete product-result, employee-list, dashboard and service-health checks for all ten frozen pilot IDs.
- `LivePilotExecutionService` connects explicit per-slot activation, scenario, diagnosis, safety, recovery, oracle, reset and reset-verification callbacks to the repeat coordinator.
- `ApplicationRecoveryActionFactory` registers and executes the Juice Shop locator/timing and OrangeHRM locator/login-readiness callbacks; evidence is recorded in `docs/evidence/application-recovery-callbacks.md`.
- Live Juice Shop diagnosis and independent-oracle executions passed; evidence is recorded in `docs/evidence/live-diagnosis-oracle-wiring.md`.

## Evidence logging card - persistent scenario/action evidence

Implemented foundation:

- Each tagged UI scenario now creates a run folder under `artifacts/results/<scenario>/<run-id>/`.
- `events.jsonl` records ordered scenario, navigation, locator lookup, click, clear, input and browser-error events; values are sanitized before writing.
- A sanitized `dom.html` snapshot is captured at scenario teardown for both passed and failed browser scenarios and referenced by a `DOM_SNAPSHOT` event. Browser-startup/teardown failures remain fail-safe and do not create fabricated snapshots.
- `scenario-result.json` records final status, duration, event-file path, screenshot path and failure summary.
- Selenium's `EventFiringDecorator` observes browser calls without changing application behavior.
- UI runners now also emit Cucumber JSON and JUnit reports under `artifacts/results/`.
- Failure screenshot capture is guarded so a browser-startup failure does not create a secondary exception.
- Hidden fault metadata, ground truth and oracle results remain outside the agent-visible evidence stream.

Verification: `mvn -q test` passed, including the evidence recorder redaction/order test. A real UI run is still required to populate a browser-event artifact and should be recorded before this card is marked Done.

## Fresh 40-card implementation audit

Audit date: 1 December 2026. The denominator is the 40 numbered Trello delivery cards (01-40); supervisor-confirmation cards and duplicate status cards are excluded. A card is fully verified only when every acceptance criterion has current code or execution evidence. A partial card has an implemented foundation but at least one acceptance criterion is not evidenced. A pending card has no executable implementation or depends on a prerequisite that is not available.

| Classification | Cards | Count | Score |
| --- | --- | ---: | ---: |
| Fully verified | 04, 05, 09, 18 | 4 | 4.0 |
| Partial | 01, 02, 03, 06, 07, 08, 10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22, 23, 24, 26, 28, 38 | 23 | 11.5 |
| Pending | 25, 27, 29, 30, 31, 32, 33, 34, 35, 36, 37, 39, 40 | 13 | 0 |

Strict completion is **4/40 = 10%**. Weighted implementation maturity, counting a partial card as 0.5, is **15.5/40 = 38.75%**. Pilot execution is independently **0/50 = 0%**. The weighted number is a progress measure, not a claim that the research experiment is complete.

Evidence used for this audit: `mvn -q test` passed; both local application health URLs returned HTTP 200; the OrangeHRM employee-form run passed 3 scenarios and 14 steps; the two-application UI smoke run passed 4 scenarios and 22 steps; live baseline oracle checks passed for both applications. The baseline restore precheck currently stops on OrangeHRM local changes, `scripts/verify-development-cases.ps1 -SkipTests` currently stops after the first of eight expected patch artifacts, and no `PILOT-*-repeat-*.json` records exist. Therefore no pilot, held-out, comparison, analysis or final-report card is counted as fully verified.

## Pilot wiring execution audit - 2 December 2026

- All eight controlled source-fault artifacts now pass `scripts/verify-development-cases.ps1 -SkipTests`.
- Frozen candidate feature files now have explicit application step definitions, source-fault activation, service restart, browser flow, independent-oracle invocation and reset cleanup hooks.
- A real `PilotCandidatesIT` execution was attempted. The first four Juice Shop source-fault candidates reached their independent oracle checks (`PILOT_ORACLE=...:PASS`), but the environment-fault case and subsequent OrangeHRM cases did not complete because service restart/readiness failed. The run produced no `PILOT-*-repeat-*.json` records.
- The failure exposed an operational sequencing issue: faulted Juice Shop must be rebuilt before restart and service readiness must be checked. The fault launcher now rebuilds the tracked server before starting it, and failed scenarios have deterministic cleanup. These changes require another clean execution before the candidate phase can be marked verified.
- Frozen pilot evidence remains **0/50**. Final confidence threshold, held-out experiments and result analysis remain blocked on successful recorded pilot runs.

Execution update (superseded by the lifecycle audit below): the earlier Juice Shop run completed 5/5 scenarios and 25/25 steps; the earlier OrangeHRM run exposed the lifecycle defect. No repeat-record files were created by that candidate smoke runner.

## Automation lifecycle fix audit - 2 December 2026

Implemented and execution-verified:

- Pilot cleanup now runs before browser shutdown through explicit Cucumber hook ordering.
- Reset failure opens a fail-fast pilot gate; later pilot scenarios cannot start after an unverified reset.
- Service restart creates a fresh WebDriver session before DOM-level baseline verification.
- WebDriverManager now resolves the exact ChromeDriver version recorded in `environment.properties`, preventing automatic patch-version drift.
- Controlled login failures are treated as diagnosis inputs rather than uncaught step failures.

Execution evidence:

- OrangeHRM pilot subset: **5 scenarios, 25 steps passed**.
- Juice Shop pilot subset: **5 scenarios, 25 steps passed**.
- `mvn -q test-compile` passed.
- `mvn -q test` passed.
- All eight source-fault patch checks passed.

This verifies the candidate lifecycle and reset boundary. It does not create the required 50 repeat records; pilot repetition, diagnosis/recovery decisions, threshold measurements and held-out evaluation remain separate research execution stages.

## Pilot repeat execution audit - 2 December 2026

The repeat runner executed the ten frozen pilot-candidate tags five times each and persisted one record per attempt under `artifacts/results/`:

- **50/50 records present**: `PILOT-*-repeat-*.json`.
- **10/10 candidate scenarios have exactly 5 records each**.
- **50/50 records have status `PASSED`**.
- The recorded candidates cover five OrangeHRM IDs and five Juice Shop IDs across locator, timing, regression and environment/service categories.
- `mvn -q test` passed after the repeat run.
- Both local application health URLs returned HTTP 200 after the run was completed and the servers were restarted.

This closes the separately requested candidate-repeat execution record requirement. These records establish Cucumber application-flow execution and repeat persistence; they do not by themselves claim that live AI diagnosis, automatic recovery, threshold selection, held-out comparison or final research analysis has been completed.

## Pilot feasibility audit implementation - 2 December 2026

Card 35 now has a repeatable audit command: `scripts/audit-pilot-feasibility.ps1`. It reads the authoritative pilot register and persisted repeat records, rejects missing or unexpected candidates, requires exactly five records per retained candidate, rejects non-`PASSED` records, checks both local application health URLs, and writes `artifacts/pilot-feasibility-report.json`. The command completed with `PILOT_SCENARIOS=10`, `PILOT_RECORDS=50`, `PILOT_PASSED=50`, `PILOT_RECORD_SET_ACCEPTANCE=True`, `ORANGEHRM_HEALTH=True` and `JUICESHOP_HEALTH=True`.

The audit deliberately records the remaining schema boundary instead of inventing measurements: per-repeat evidence paths, diagnosis output, risk decision, recovery result and oracle outcome are not fields in the current `ScenarioRunRecord`. Therefore this implementation verifies candidate repeatability and application availability, but does not claim final confidence-threshold selection or complete AI/healing feasibility analysis.
## Current full-record persistence audit (2 December 2026)

The pilot step lifecycle now writes versioned `pilot-execution-v1` records under the configured full-results directory. Each record contains the evidence path, diagnosis/API usage snapshot, risk assessment, safety decision, recovery result, independent-oracle result and reset verification. The append-only store rejects duplicate repeat keys; an existing record is never silently overwritten.

Execution evidence currently shows the persistence path working for the recorded runs. However, the results folders contain historical and corrected outputs together, rather than one clean authoritative 50-record set. The strict audit therefore does not claim pilot completion until one directory contains exactly the ten frozen scenario IDs, five full records per ID, and every record passes the schema/diagnosis/risk/oracle/reset checks.

The current recorded safety reason is `threshold-not-frozen`, so recovery is intentionally denied. Where the four risk-factor inputs are unavailable, the record stores `UNKNOWN` with `evidenceComplete=false`; it does not invent a risk score. API token/latency usage is captured; estimated cost remains null when the provider response does not expose pricing. Final threshold selection, recovery-rate analysis and held-out evaluation remain separate requirements and cannot be marked complete from these persistence records alone.

Use `scripts/audit-pilot-feasibility.ps1 -FullResultsDirectory <authoritative-full-results-directory>` after a clean execution. The command reports both the basic repeat set and the expanded full-record acceptance separately and fails closed on missing, duplicate or incomplete records.

Point 1 boundary verification: `PilotRepeatOutputBoundaryTest` passed for new-directory creation and rejection of an existing dataset. A direct runner invocation against the current non-empty `artifacts/results` also failed before any scenario started with `Pilot output directory must be new or empty`. This confirms that historical output cannot be silently mixed into a new pilot run.

## Point 2 execution blocker (2 December 2026)

The fresh authoritative run was started only after both HTTP health checks returned 200. Fifteen records were persisted before the runner stopped on `PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001` repeat 5. The failed repeat was retained as `INCOMPLETE`; it was not overwritten.

Manual verification found the actual blocker: MariaDB crashed with InnoDB page/tablespace corruption and OrangeHRM returned a fatal PDO connection error. The configured database snapshot `artifacts/baselines/orangehrm_research.sql` is not present, so an application database restore cannot be performed from a verified project artifact. The runner was therefore stopped fail-closed and both application servers were stopped. The remaining 35-repeat execution must not be retried until a verified OrangeHRM database baseline/snapshot is restored and both the database and login page pass independent health checks.

## OrangeHRM locator-recovery blocker audit - 4 December 2026

The source-fault launcher now rebuilds the OrangeHRM Vue client with the repository's verified `src/client/package.json` `build` script (`vue-cli-service build --dest ../../web/dist`) after a source patch and before Apache serves the application. PowerShell parsing passed, and the production build completed successfully.

The first live retry exposed a separate environment fault: MariaDB had two `mysqld` processes and the `mysql` Aria grant tables contained checksum corruption. HTTP inspection showed OrangeHRM returning a PHP PDO `1044 Access denied` error, so Selenium could not reach the login or employee page. The stale process was stopped, the documented `mysqlcheck --auto-repair --extended --databases mysql` repair completed, and the existing `orangehrm_app` accounts were granted access to `orangehrm_research` without changing credentials. Independent HTTP verification then returned the OrangeHRM HTML login page instead of the fatal database error.

Fresh controlled execution evidence:

- Scenario: `PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001`, threshold `60`, condition `P_CONFIDENCE`, explicit development permissions.
- `RISK_FACTS_VALIDATION valid=true`; all four approved facts persisted from `events.jsonl` with score `0`.
- Live diagnosis: `abstained=false`, `diagnosisReason=diagnosed`.
- Safety: `recoveryPermitted=true`, `safetyReason=recovery-permitted`.
- Recovery: `executed=true`, `reason=recovery-executed`.
- Independent employee-list oracle: `PASS`.
- Scenario result: `PASSED`; OrangeHRM baseline reset and verified; source restored to `orangehrm-employee-list`.
- Evidence directory: `artifacts/results/OrangeHRM_employee-list_locator_drift_candidate/2026-12-04T05-26-34.135121500Z-c9c8a2e6/`.

This resolves and verifies the OrangeHRM compiled-asset/database environment blocker and one real application-specific recovery callback. It does not claim that the complete 5-condition x 4-threshold comparison matrix or the full 50-run research measurement is complete.

## Comparison-matrix execution boundary - 4 December 2026

The live matrix driver is now implemented at `scripts/run-comparison-matrix.ps1`. It requires a new/empty output directory, an explicit map of exactly ten approved per-run risk-review files, the approved dataset (`development` or `pilot`), an explicit scenario-permission flag, an explicit hard-stop value, and the verified B2 sandbox manifest. It generates a plan before execution and loops the five confirmed conditions, four thresholds and five frozen repeats for every mapped candidate. Any missing, duplicate or unverified input stops the run before a browser starts.

The tracked `config/comparison-review-map.properties.example` is only a format template. It intentionally contains no invented review paths or scores. Until the ten current fresh review paths are explicitly mapped, the matrix driver must remain in plan/input-validation state; historical 50-record evidence is not silently reused.

The explicit map is now present at `config/comparison-review-map.properties`, with ten approved fresh review files. Plan-only audit passed with exactly `MATRIX_PLAN_ENTRIES=1000` (5 conditions x 4 thresholds x 10 candidates x 5 repeats), and the generated plan is retained under `artifacts/results/comparison-matrix-plan-2026-12-04/matrix-plan.json`. The plan is not research execution evidence; the 1,000 live browser entries still need to be executed and independently audited before comparison results or a final threshold can be claimed.

## Revised comparison target (4 December 2026)

The earlier 1,000-record target is superseded for the official comparison run. The
revised runner configuration uses the dedicated
`config/comparison-review-map-360.properties` map, six frozen scenarios and three
repetitions: `5 conditions × 4 thresholds × 6 scenarios × 3 repetitions = 360`.
The plan-only audit passed with `MATRIX_PLAN_ENTRIES=360` in
`artifacts/results/comparison-matrix-plan-2026-12-04-360-v2/matrix-plan.json`.
The prior 1,000-run process was stopped and its records remain historical; they are
not mixed into the revised 360-record dataset.
### Card 22 oracle measurement reporting (4 December 2026)

`OracleMeasurementReport` and `scripts/audit-oracle-measurements.ps1` now scan only
`pilot-execution-v1` records and report explicit overall and per-scenario
denominators. PASS, FAIL, UNKNOWN and NOT_EXECUTED remain separate; unrelated
planning JSON is excluded. Targeted unit and live baseline oracle tests passed.
The current 50-record audit reports denominator 50, oracle executed 40, PASS 28,
FAIL 11, UNKNOWN 1 and NOT_EXECUTED 10. This completes the reporting/denominator
implementation, but does not claim that the missing oracle executions or a fresh
comparison matrix have been run.

## OrangeHRM database baseline recovery and smoke verification (4 December 2026)

The earlier database blocker was re-audited against the workspace. Both tracked
MariaDB dumps were found under `artifacts/baselines`; the authoritative
`orangehrm_research.sql` SHA-256 is
`A93530DFDA9913EBAD57EF79C6913420EF7B5ACE0E9AA2C5A3FFD9696A483192`.
The original XAMPP data directory remains preserved because its InnoDB corruption
was independently recorded. A separate `runtime/xampp/mysql/data-recovery-20261204`
directory was initialized and the dump was imported through stdin with a checked
exit code. The exact `orangehrm_app` credentials were read from the checked-in
OrangeHRM `lib/confs/Conf.php`; the account was recreated only in the recovery
directory and granted access to `orangehrm_research`.

The restore script now fails closed: it no longer uses an interactive `source`
command, recreates the application grant, and verifies both `hs_hr_employee` and
`hs_hr_config` before reporting success. PowerShell parsing passed. A real restore
completed with exit code 0; root and application-user queries both returned an
employee count of 2 and the `instance.identifier` row. The launcher now uses the
verified recovery data directory through `my-research-recovery.ini` and validates
the schema query in addition to `mysqladmin ping`.

Independent HTTP verification returned OrangeHRM login HTML without PDO/fatal/Access
Denied output. The OrangeHRM UI smoke flow then passed after separating the
source-backed employee-list page-container readiness check from the table locator
used by locator-drift detection. Maven unit tests passed (85 tests), and the
OrangeHRM-only UI smoke run passed. This resolves the database baseline prerequisite;
the fresh 360-record comparison matrix still requires its own execution and audit.

## Backlog implementation audit before the 360-run matrix (4 December 2026)

Frozen-configuration guard tests passed, and the OrangeHRM employee-list workflow
was corrected to use the page-container readiness condition rather than the table
locator used by locator-drift detection. The Juice Shop overlay handler now waits
for the asynchronous welcome-modal backdrop to clear before reusable search,
product-detail and basket actions. Targeted OrangeHRM employee creation (3
scenarios/14 steps), Juice Shop checkout (1/8 steps) and Juice Shop registration
(3/15 steps) executions passed.

The committed development-fault verification script passed for all eight source
patches and required environment scripts. This verifies patch applicability and
reversibility artifacts; it is not a claim that all fault variants have already
been run as research measurements. The full Maven suite also passed. Cards 07,
08, 09, 10, 11, 12, 13, 15, 16, 17, 18, 20 and 23 were updated with command
evidence and moved to Done. Card 06 remains open because the frozen-configuration
guard is unit-verified but is not yet integrated into a held-out execution entry
point. Cards 24-27 require live application fault executions for their full
acceptance criteria; artifact verification alone does not close them. The 360-run
matrix remains deliberately unstarted.

## In-progress card re-audit (4 December 2026)

The eight cards currently in Trello In Progress were rechecked. Targeted
recovery, oracle, pilot-pipeline, comparison, sandbox and record-store tests
passed, and both application health URLs were independently reachable after
restoring the OrangeHRM timing patch. Cards 21 and 22 still require fresh live
records proving recovery/original-assertion/oracle/reset phases; Card 35 still
requires valid pilot feasibility records. Cards 24-27 have verified reversible
artifacts and tests, but their full acceptance criteria require live fault
activation and application-specific outcome evidence. Card 06 has the held-out
guard at the orchestration boundary, while the active matrix entry point still
does not invoke that held-out method. No card was marked Done without its
acceptance evidence.

## Card 06 held-out runner integration (4 December 2026)

The comparison runner now accepts the `held-out` dataset only with an explicit
frozen configuration manifest and effective configuration file. It canonicalizes
non-secret key/value settings, verifies the SHA-256 digest, and fails before plan
or browser execution when the manifest is missing or the settings differ. A
negative invocation failed with the required missing-manifest message. A positive
plan-only invocation using a generated test manifest passed with
`MATRIX_PLAN_ENTRIES=360`. Java `FrozenConfigurationGuardTest` and
`ComparisonOrchestratorTest` also passed. The test manifest is measurement evidence
only; no held-out browser run was started.

## Card 27 controlled genuine-regression executions (5 December 2026)

Four application-specific genuine-regression candidates were executed against
the locally hosted applications after their source faults were activated. Each
run produced a complete persisted record containing the browser steps, live AI
diagnosis, four-factor risk evidence, safety decision, recovery phase, independent
oracle result, reset verification and API usage. The scenario evidence records are:

- OrangeHRM employee list: `artifacts/results/pre-matrix-orange-regression-employee-20261205-r2/PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001-repeat-1-full.json`
- OrangeHRM dashboard action summary: `artifacts/results/pre-matrix-orange-dashboard-20261205-r4/PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001-repeat-1-full.json`
- Juice Shop Apple search: `artifacts/results/pre-matrix-juice-apple-20261205-r15/PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001-repeat-1-full.json`
- Juice Shop Banana search: `artifacts/results/pre-matrix-juice-banana-20261205-r7/PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001-repeat-1-full.json`

All four records have `status=PASSED`, `diagnosis.primaryCause=GENUINE_REGRESSION`,
an executed independent oracle with `outcome=FAIL`, and `reset.verified=true`.
The OrangeHRM oracles independently observed the intentionally empty employee list
or missing dashboard action-summary widget. The Juice Shop oracles independently
observed that the faulted search did not expose a valid expected result state.
The API usage section is populated for each run (one request, within the deadline).

Recovery was attempted but not executed for these genuine-regression variants,
with the persisted reason `recovery-callback-unavailable`. This is an explicit
fail-closed result: no approved recovery callback exists for an application
behaviour defect, so the framework did not invent or apply a recovery action.
The source patches were reset after each run and the baseline reset gate verified.

This closes the live application-fault and independent-oracle evidence required
for Card 27. It does not close Cards 21, 22 or 35, and it is not evidence that the
revised 360-record comparison matrix has been executed.

## Oracle/recovery re-audit after Card 27 (5 December 2026)

The live oracle integration tests initially exposed two test-harness defects, not
application-oracle ambiguity: the baseline test used genuine-regression IDs (whose
contract is to return `FAIL`) and the Juice Shop result helper treated the paginator's
initial `0 of 0` state as a settled empty result. The baseline test now uses dedicated
baseline oracle IDs and the helper waits for an application product or the explicit
empty-state component. The optional Juice Shop overlay dismissal also clicks the
application-owned backdrop when the asynchronous welcome modal remains present.

Re-audit command:
`mvn -q -Dtest=ApplicationRecoveryCallbacksIT,RecoveryActionRegistryTest,IndependentOracleExecutionIT,OracleMeasurementReportTest test`

Result: exit code `0`. This verifies the independent baseline oracles and recovery
registry tests against both local applications. It does not change the historical
pilot records and does not claim that the 360-record matrix has run.

## Candidate recovery re-audit (5 December 2026)

Two fresh P-Confidence candidate measurements were executed with threshold 60 and
complete source-backed risk facts:

- OrangeHRM locator: `artifacts/results/current-audit-P-confidence-60-orange-locator-1/PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001-repeat-1-full.json`
- OrangeHRM timing: `artifacts/results/current-audit-P-confidence-60-orange-timing-1/PILOT-ORANGEHRM-TIMING-LOGIN-001-repeat-1-full.json`

Both records have complete LOW risk evidence, `recovery.executed=true`, original
assertion success, independent oracle `PASS`, reset verification true and one API
request within the deadline. The Juice Shop locator callback selector was aligned
with both source/runtime-verified search labels and compile/recovery tests passed.
A fresh Juice Shop locator measurement still recorded
`recovery-callback-unavailable` because the search control was not present at the
callback point; that record is retained and does not count as successful recovery.

This advances Card 21 evidence but does not complete it. The full 360-record matrix,
all candidate thresholds, complete Juice Shop recovery coverage, oracle denominator
closure and statistical analysis remain pending.
## Recovery lifecycle re-audit (5 December 2026, latest)

- The Juice Shop locator candidate now uses the source-backed distinction: clean baseline `Open search`; injected variant `Open product search`.
- Fault activation now rebuilds the frontend and restarts only the Node process owning port 3000; non-Node listeners are refused.
- The callback returns from the observed `#/search` route to `#/`, executes the approved alternate locator, and a fresh live candidate record verified `recovery.executed=true` and `reset.verified=true`.
- The same record did not verify the post-recovery Apple result grid within the configured 10-second readiness limit; therefore Juice locator recovery/oracle closure remains In Progress.
- No full comparison-matrix or threshold result was counted from this run.
## Juice Shop locator recovery re-audit (5 December 2026, latest)

- Manual browser verification confirmed that the faulted Juice Shop still supports the Apple search and exposes the expected result products.
- The automation defect was an SPA lifecycle race: after the controlled service restart, the existing WebDriver was stale and the first hash navigation could initialise before the product datasource was attached.
- The pilot activation path now creates a fresh WebDriver after the faulted service restart. The reusable search component also reloads the same observed `/search?q=Apple` route once after `app-root` is present, then waits for an application-owned result or empty-result state.
- Compile verification passed with `mvn -q -DskipTests compile`.
- Fresh approved candidate execution: `artifacts/results/recovery-audit-juice-locator-fixed-20261205-r3/PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001-repeat-2-full.json`.
- Execution evidence: recovery `executed=true` (`recovery-executed`), original assertion `passed=true`, independent oracle `PASS` (`visible=true, empty=false`), and reset verification `true`.
- Diagnosis in this run was `ENVIRONMENT_FAILURE` with 15% confidence; this run verifies the recovery/result/oracle lifecycle, not a final diagnosis-quality or threshold conclusion.
- The focused Cucumber scenario passed 1 scenario and 7 steps. The full comparison matrix remains separate and is not claimed complete by this run.
- The diagnosis evidence contamination was fixed by recording the caught authenticated-flow exception as `CONTROLLED_FLOW_FAILURE` and promoting that observed failure into the agent-visible evidence package when no Cucumber step exception exists.
- Fresh re-audit: `artifacts/results/recovery-audit-juice-locator-fixed-20261205-r4/PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001-repeat-3-full.json` diagnosed `LOCATOR_DRIFT` with 62% confidence; recovery executed, original assertion passed, oracle `PASS`, and reset verified.
- The AI call completed through the primary transport (`attempts=1`, outcome `diagnosed`). Transient startup browser errors remain retained in raw events for auditability, but they no longer replace the explicit controlled-flow failure in the agent-visible diagnosis contract.
- Re-audit execution (5 December 2026): `artifacts/results/recovery-audit-juice-locator-fixed-20261205-r5/PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001-repeat-4-full.json` again produced `LOCATOR_DRIFT` (60% confidence), recovery executed, original assertion passed, oracle `PASS`, reset verified, and complete risk evidence. This confirms the evidence-package fix is repeatable.
- Evidence-phase classification implementation and audit (5 December 2026): raw browser events now carry `READINESS_GATE` during startup/retry checks, the caught injected-flow exception is persisted as `CONTROLLED_FLOW_FAILURE`, and `diagnosis-input.json` stores the exact sanitized agent-visible view. Compile plus evidence unit tests passed. Fresh execution persisted 20 readiness events, 1 controlled-flow failure and the diagnosis input file. That run could not complete live diagnosis because both bounded API transports hit `SSLHandshakeException`; recovery denial and oracle `UNKNOWN` were therefore fail-closed and not counted as application evidence.
- Minor evidence-gap audit (5 December 2026): controlled failures now include the Cucumber step name, a failure-time DOM snapshot is captured before diagnosis, and `EvidencePackageFactoryTest` covers the controlled-failure path. Fresh execution `artifacts/results/evidence-phase-audit-20261205-r3/PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001-repeat-2-full.json` verified `LOCATOR_DRIFT` (70%), recovery executed, original assertion passed, oracle `PASS`, reset verified, `diagnosis-input.json` present, and the failure DOM file present. Compile and the factory test passed.
