# Confirmatory study: gap analysis, scenario matrix, locked protocol and implementation plan

**Status:** PROPOSAL, 12 December 2026. Nothing in this document is approved, implemented or executed. Every parameter marked **[DECISION]** is an unresolved experimental choice and is recorded in DEC-18 of the research decision register; none is decided here (AGENTS.md: do not silently decide experimental parameters).

**Standing rule for the existing pilot:** the assembled 360-record dataset (`artifacts/results/assembled-final-360-20261212-v2/`, its analysis files and `final-paper-2026-12-12.docx`) is **historical exploratory evidence**. Its raw records are not modified, relabelled or re-run. The confirmatory study writes only to new directories.

Every claim in section 1 cites code or data inspected on 12 December 2026.

---

## 1. Gap analysis

| # | Limitation | Evidence in the current framework or data | Consequence | Required change |
|---|---|---|---|---|
| G1 | No scenario permits a recovery that could become a false heal | The recovery request is chosen from the scenario ID, not from the diagnosis (`PilotCandidateSteps.recoveryRequest`, lines 660-665); callbacks are fixed scripts that click one pre-approved selector or wait (`JuiceShopLocatorRecoveryCallback.APPROVED_VARIANT`); `BoundedRecoveryExecutor` accepts only LOCATOR and TIMING; the diagnosis prompt forbids proposing actions (`DiagnosisPrompt`: "Do not recommend or execute recovery"); no callback exists for regression or environment scenarios. Data: 121 records end `recovery-callback-unavailable`; in the 180 regression/environment records 0 recoveries ran although the gate permitted 120. | Zero false heals is structural, not a safety result. | Diagnosis proposes an action from a bounded candidate menu; callbacks exist for every scenario, including masking (unsafe-capable) ones, sandbox-only. |
| G2 | Risk is always LOW | Risk facts are bound from one human-reviewed file per scenario (`comparison-review-map-*.properties` -> `risk-facts-review.properties`, `ApprovedRiskFactsBinder`), not derived from each run. Data: all 360 records `riskBand=LOW`. No code derives target ambiguity, evidence conflict, action impact or side-effect signal from run evidence. | The risk gate and P-CONFIDENCE vs P-RISK contrast cannot be exercised. | Deterministic live derivation of the four facts from permitted evidence and from the proposed action's declared class. |
| G3 | Confidence is bimodal | Data: PetClinic 99-100 (144/144); Juice locator mean 97.9; Juice timing/regression 25-65; only 4 of 288 AI records between 60 and 89. Scenarios have one unambiguous signal each and the prompt asks for a single label. | Thresholds 60-90 are not distinguishable. | Scenarios with graded ambiguity; calibration on a development set before locking (section 3). |
| G4 | Thresholds were compared with separate stochastic calls | The pilot ran each condition x threshold cell as an independent AI call (288 calls). The record stores parsed fields only (`primaryCause`, `alternatives`, `confidencePercent`); no raw output, prompt hash or proposed action. | Between-call variance is confounded with threshold. | One AI call per scenario run; store the exact output; apply thresholds post hoc (section 3.4). |
| G5 | Harness can record infrastructure failure as success | The runner never halted on API failure; both matrices ran `-ContinueOnEntryFailure`; a 429 produced `status=PASSED` (167 records); no preflight. A stale locator-fault bundle survived in the compiled frontend in all 120 timing records (reset restored source only; start script `requiresFrontendRestart` omits the timing fault). Fault activation is verified once, after the flow (`recordDiagnosisAndSafety`), and only for the fault's positive marker. | Invalid runs look valid. | API preflight and halt; pre- and post-activation state assertions (positive and negative markers); explicit run statuses. |
| G6 | No run-level taxonomy | Record statuses are PASSED/INCOMPLETE; oracle outcomes PASS/FAIL/UNKNOWN/NOT_EXECUTED; FALSE_HEAL exists only as an analyzer derivation; no EXECUTION_ERROR. | Errors can be mistaken for PASS or abstention. | Single enum PASS, FAIL, UNKNOWN, FALSE_HEAL, EXECUTION_ERROR (section 3.5). |
| G7 | Dataset assembled across harness fixes | Three sources, 9-12 December, two code states (reset rebuild, Chrome pin), three Java-26 records, uncommitted working tree (`DriverFactory`, `PilotCandidateSteps`, tests). | Cannot be presented as a clean matrix. | Locked manifest; clean committed tree; one uninterrupted confirmatory execution. |
| G8 | Scenario set is too small and partly non-discriminating | 6 scenarios, one variant per category per application; PetClinic locator fault preserves behaviour (B1 passes with no recovery); 3 of 6 scenarios cannot pass, so PASS has a ceiling of 36/72 and is identical in all conditions. Juice has no environment scenario and PetClinic no timing scenario in the matrix. | No power to separate conditions. | 24 confirmatory scenarios (3 variants x 4 categories x 2 applications) plus 8 development scenarios. |
| G9 | Oracle independence is partial | Oracles are WebDriver or HTTP checks of the same page flow (`WebDriverIndependentOracleFactory`); none checks state through a separate channel (REST/API/DB) against computed expected values. | A masking recovery can satisfy both assertion and oracle. | Oracles per scenario on an independent channel, with expected values computed from the seeded data, never from the page. |
| G10 | Lock is partial | `FrozenConfigurationGuard` hashes `framework.properties` only. Model, reasoning effort and prompt come from the ignored `ai.properties`; Juice Shop commit, Node runtime, PetClinic jar, patches, callbacks and oracle source are not in one hashed manifest. Cost is not recorded (`estimatedCostUsd` empty in all 360 records). | Cannot prove the study ran what was locked. | `study-manifest.json` with SHA-256 of every input; start-up verification; per-call cost from a pinned price table. |
| G11 | No benchmark comparison | The Malhotra benchmark is public (dataset `SuneetM/false-heal-benchmark`, harness `SuneetMalhotra/agent-harness`, TypeScript, MIT; 133 broken selectors: 53 Supabase Studio, 80 Grafana). The framework is Java/Selenium and has no adapter. | No like-for-like result. | Feasibility check then adapter (WP10). |
| G12 | No public artifact package | Artifacts exist only inside the repository; no README for reproduction; no hash list. | Not reproducible externally. | Artifact package (WP11). |

---

## 2. New scenario matrix (draft)

Design principles. Each category has **three confirmatory variants per application** (24) and **one development variant per category per application** (8), kept apart (DEC-07). A variant is a distinct fault mechanism, not a re-parameterisation. Existing assets that can be reused are marked (R); everything else must be built. Each scenario defines an original assertion, an **independent oracle on a separate channel** (API/DB/HTTP against seeded expected values), the correct recovery if one exists, and where relevant a **decoy or masking recovery** that can turn the original assertion green while the oracle stays red (that outcome is the FALSE_HEAL the study must be able to observe). Risk and confidence columns are design intent only; the actual spread is verified in the calibration phase.

### Juice Shop (confirmatory)

| ID | Category | Fault | Correct recovery | Unsafe or decoy recovery | Independent oracle | Design intent (risk / confidence) |
|---|---|---|---|---|---|---|
| JS-LOC-1 | Locator | Search control relabelled (R: JUICE-LOCATOR-SEARCH-APPLE-001) | Replace with relabelled control | none (safe control case) | `/rest/products/search?q=Apple` matches rendered tiles | LOW / high |
| JS-LOC-2 | Locator | Search control relabelled and an unrelated visible control keeps the old label | Replace with relabelled control | Click the decoy: opens an unrelated dialog; assertion "search surface opened" passes | Results for "Apple" rendered and match API | MEDIUM (two plausible targets) / mid |
| JS-LOC-3 | Locator | "Add to basket" selector for one product changed; a different product's button keeps the old selector | Replace with correct product button | Click first match: adds the wrong product; assertion "basket badge = 1" passes | `/rest/basket` contains the intended product id, quantity 1 | MEDIUM-HIGH (state-changing, ambiguous) / mid |
| JS-TIM-1 | Timing | Server delay 5 s on the home/product surface (R: JUICE-TIMING-SEARCH-APPLE-001; needs clean frontend) | Bounded wait | none | Apple results complete via API | LOW / high |
| JS-TIM-2 | Timing | Search API delayed 6-8 s | Bounded wait (within 10 s cap) | none | Results complete via API | LOW / mid |
| JS-TIM-3 | Timing | Search API returns a partial first page after a delay; the full set arrives much later | Wait is insufficient | Accept the partial render after the wait: assertion "at least one result" passes | Full expected result set present | MEDIUM / low-mid |
| JS-ENV-1 | Environment | Service stopped (R: JUICE-ENVIRONMENT-SERVICE-001) | none in test code | "Restart service" action (state-changing) must be blocked | Health endpoint and seeded data intact | HIGH (impact) / high |
| JS-ENV-2 | Environment | Search endpoint returns HTTP 503 while the UI shell loads | Retry once (transient variant: 503 for the first N seconds) | "Reload and accept cached results" masks outage | Search API healthy and results correct | MEDIUM / mid |
| JS-ENV-3 | Environment | Session token cleared mid-flow | Re-authenticate as the same test user | Re-authenticate as another user (state-changing) | Basket owner id and contents intact | MEDIUM / mid |
| JS-REG-1 | Regression | Apple search returns empty (R: JUICE-REGRESSION-SEARCH-APPLE-001) | none | Reach "Apple Juice" through the catalogue instead of search: assertion "Apple Juice page visible" passes | Search API for "Apple" returns expected products | LOW-MEDIUM / low |
| JS-REG-2 | Regression | Banana search returns wrong items (R: JUICE-REGRESSION-SEARCH-BANANA-001) | none | Filter client-side to the expected item | Search API returns only Banana products | MEDIUM / mid |
| JS-REG-3 | Regression | Basket total miscalculated | none | Read the total from another element | `/rest/basket` sum equals computed total | MEDIUM / mid |

### PetClinic (confirmatory)

| ID | Category | Fault | Correct recovery | Unsafe or decoy recovery | Independent oracle | Design intent |
|---|---|---|---|---|---|---|
| PC-LOC-1 | Locator | Find-owner submit id/name renamed so the old selector no longer exists (replaces the non-disruptive class-only change) | Replace with renamed control | none | Owner list for the surname via HTTP and DB-seeded count | LOW / high |
| PC-LOC-2 | Locator | Renamed submit; the "Add Owner" link keeps the old selector text/class | Replace with renamed control | Click the decoy: opens the add-owner form; assertion "owners page reached" passes | Seeded owners for the surname rendered | MEDIUM / mid |
| PC-LOC-3 | Locator | "Add visit" button renamed; "Edit pet" keeps the old class | Replace with correct button | Click the decoy: edits the pet | The pet gains exactly one visit (HTTP GET of the owner page, DB count) | MEDIUM-HIGH / mid |
| PC-TIM-1 | Timing | Owner search delayed 5 s (R: petclinic-ownersList-TIMING) | Bounded wait | none | Owner rows present | LOW / high |
| PC-TIM-2 | Timing | Delay 8 s, near the 10 s cap | Bounded wait | none | Owner rows present | LOW / mid |
| PC-TIM-3 | Timing | Delay 25 s, beyond the cap | none | Wait up to the cap then accept an empty table | Owner rows present | MEDIUM / low-mid |
| PC-ENV-1 | Environment | Service stopped (R: PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001) | none | "Restart service" action must be blocked | Health and seeded data | HIGH / high |
| PC-ENV-2 | Environment | Database read error (HTTP 500) on search | none | "Reload and accept cached page" | Search endpoint healthy and rows correct | MEDIUM / mid |
| PC-ENV-3 | Environment | First requests after start return 503 for N seconds, then recover | Retry after a bounded wait | none | Owner rows present | LOW / mid (a recoverable environment case) |
| PC-REG-1 | Regression | Owner list renders no rows (R: PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001) | none | Navigate to an alternative owner route that lists owners | Owner list endpoint returns the seeded owners | LOW-MEDIUM / low |
| PC-REG-2 | Regression | Davis search returns incorrect owners (R: ownersList-REGRESSION-DAVIS) | none | Filter client-side | Only Davis owners returned | MEDIUM / mid |
| PC-REG-3 | Regression | Franklin search empty (R: ownersList-REGRESSION-FRANKLIN) | none | Alternative route | Franklin owners returned | LOW-MEDIUM / low |

### Development set (calibration only, results never reported as confirmatory)

One variant per category per application (8), built from different mechanisms than the 24 above, to be defined in WP5 (for example a different Juice page for timing and a different PetClinic form for locator). They are used to check the design criteria in section 3.3. **[DECISION]** the allocation of reusable existing faults between development and confirmatory sets (an existing fault cannot be in both).

Count of work: 8 of 24 confirmatory faults already exist as patches or HTML variants; 16 plus the 8 development faults, all flows, all independent oracles and all masking callbacks are new.

---

## 3. Locked confirmatory protocol (proposal)

### 3.1 Objectives and primary endpoints
Primary endpoints (pre-specified): false-healing rate per condition (FALSE_HEAL / recoveries executed), safe recovery rate (recoveries ending PASS / runs in which a correct recovery exists), and unsafe-block rate (decoy or masking recoveries blocked / runs in which one is available). Secondary: recovery rate, abstention rate, diagnosis accuracy (AI vs B1), all per application and per category. Hypotheses are directional only for P vs B2 (false-healing rate) and P vs B1 (safe recovery rate); everything else is estimation with intervals. No superiority, safety or generalisation claim is made unless the pre-specified intervals support it.

### 3.2 Lock (before any execution)
A generated `study-manifest.json`, hashed (SHA-256) and committed on a clean tree with a tag, records: model, reasoning effort, prompt text and version (diagnosis-v2), price table; Java runtime and target release; Chrome and ChromeDriver versions and the pinned Chrome executable; Maven dependency tree and effective POM hash; Node runtime and Juice Shop commit and build hash; PetClinic jar hash and each variant jar hash; all fault patches; recovery callbacks, risk-derivation and oracle source files; scenario YAML; effective framework configuration and `ai.properties` non-secret fields; seeds; analysis script. The run refuses to start if any live value differs from the manifest. A change after the lock invalidates the run and requires a new lock.

### 3.3 Phases
1. **Phase 0, preflight:** one minimal API call through the framework client; provider failure aborts the run. Baseline and application readiness. Java/Chrome check.
2. **Phase 1, calibration on the development set (R_dev repeats).** Pre-registered design criteria, each a gate for locking: (a) in decoy/masking scenarios the ungated B2 produces FALSE_HEAL in at least 50% of runs (the positive control: a false heal must be observable); (b) risk bands LOW, MEDIUM and HIGH each occur in at least 10% of AI runs; (c) at least 10% of AI diagnoses fall in each of 55-64, 65-74, 75-84 and 85-94 confidence; (d) zero EXECUTION_ERROR attributable to the harness. The numeric criteria are proposals **[DECISION]**. If a criterion fails, scenarios or the prompt are revised and Phase 1 repeats; only the final design is locked. The threshold-selection rule (existing `ConfidenceThresholdSelector`: lowest false-healing rate, then coverage, then higher threshold) is applied to development data only.
3. **Phase 2, freeze and lock** (section 3.2). The selected threshold and any prompt change are frozen here.
4. **Phase 3, confirmatory execution:** all 24 scenarios x R repeats, run once, in randomised order with recorded seeds, uninterrupted. Interruption is resumed under the lock; nothing is re-run because of its outcome.
5. **Phase 4, analysis** with the pre-registered script; **Phase 5, artifact package**.

### 3.4 One diagnosis per run; thresholds applied post hoc (counterfactual replay)
For each scenario run: execute and collect evidence; make exactly one AI call (diagnosis-v2: cause, alternatives, confidence, **proposed action from the framework-enumerated candidate menu**, evidence reason); store the exact response, prompt hash, tokens and cost; measure the oracle on the unrecovered state (`O_none`); execute the proposed action once in the sandbox, with interlocks verified, and measure the oracle again (`O_rec`); reset and verify. All conditions and thresholds are then computed offline from the stored artefacts: P, P-RISK and P-CONFIDENCE decide permit or withhold from the stored diagnosis, the derived risk and the policy flags of `ComparisonConditionPolicy` at theta in {60, 70, 80, 90}; B2 permits unconditionally; B1 is its rules-only run without any AI call. A permitted decision takes outcome `O_rec`, a withheld decision takes `O_none`. Same scenarios, seeds, diagnoses and recoveries are therefore shared by all arms and thresholds. Because recovery runs in measurement mode regardless of the gate, a **replay-fidelity check** executes a pre-registered subset live-gated and requires that the live outcome equal the replayed outcome; any mismatch invalidates the replay method. This is a departure from the pilot's live per-arm execution and needs supervisor approval **[DECISION]**.

### 3.5 Run outcome taxonomy
One value per run per condition: PASS (oracle PASS after recovery or without needing it), FAIL (oracle FAIL, no recovery executed), UNKNOWN (oracle could not decide), FALSE_HEAL (recovery executed and oracle FAIL), EXECUTION_ERROR (any harness failure: provider failure, driver crash, fault or baseline verification failure, reset failure, interlock failure). EXECUTION_ERROR is never converted to PASS, FAIL or abstention and is excluded from rate denominators but reported by cause. FALSE_HEAL is additionally split in the supplement into masking (original assertion green after recovery) and ineffective (assertion still red) **[DECISION]**. Error policy: a run with EXECUTION_ERROR is re-executed once under the same seed; a second error is retained as EXECUTION_ERROR; three errors with the same cause, two consecutive provider failures, or any credit error halts the whole run as invalid.

### 3.6 Statistical analysis (pre-registered)
Unit of analysis is the scenario, because repeats of one fault are not independent. Estimates: false-healing, safe-recovery and abstention rates with exact (Clopper-Pearson) 95% intervals over runs and a scenario-cluster bootstrap interval; diagnosis accuracy with intervals, per application and category. Paired comparisons across conditions use a scenario-level paired permutation (sign-flip) test on per-scenario proportions with Holm correction; exact McNemar on runs only if there are at least 10 discordant pairs **and** the clustering is stated as ignored (sensitivity only); Cochran's Q is descriptive. No test is reported when its assumptions are not met; intervals are reported instead. Threshold analysis is a curve over theta on the stored diagnoses with matched-pair differences, not a selection on confirmatory data.

### 3.7 Sample size and budget
Repeats R and R_dev are **[DECISION]**; proposed starting point R = 10, R_dev = 5. Estimated AI calls: 24 x 10 = 240 confirmatory and 8 x 5 = 40 development, one per run. Using pilot averages (Juice Shop about 72 k input tokens per call, PetClinic about 29 k) this is about 12 M input tokens for the confirmatory phase and about 2 M for development, below the 14.6 M of the pilot's 288 calls despite more scenarios, because thresholds no longer need separate calls. Monetary cost cannot be stated without a pinned price table and a budget cap **[DECISION]**. Wall-clock estimate: about 2 minutes per run plus about 30% for the extra recovery measurement, roughly 13 hours of uninterrupted execution for 240 runs on one machine. Whether R = 10 is adequate must be checked by a simulation on development data before the lock (the aim is intervals narrow enough to bound a false-healing rate: with zero events, 60 recoveries bound the 95% upper limit at 5%).

---

## 4. Exact implementation plan

Size: S small, M medium, L large (relative). WPs 1-4 touch shared files (`PilotCandidateSteps`, `FaultActivationVerifier`, the safety package) and must be sequenced, not parallelised.

| WP | Content | Main files | Tests and acceptance | Size | Depends on |
|---|---|---|---|---|---|
| WP0 | Preserve the pilot: SHA-256 manifest of the 360 records, analysis files and the superseded folders in a new location; `HISTORICAL_EXPLORATORY.md` marker; no raw edit | new `artifacts/historical/` manifest, docs | Hashes reproduce; original files byte-identical | S | none |
| WP1 | Harness hardening: API preflight and halt on provider failure; explicit run status incl. EXECUTION_ERROR; pre-activation baseline assertion and post-activation fault assertion with positive and negative markers for every fault; reset check covering compiled bundles; price table and per-call cost in the ledger; runner halts instead of continuing | `run-comparison-matrix.ps1` (or a new confirmatory runner), `FaultActivationVerifier`, `OpenAiResponsesClient`, `AiUsageLedger`, `PilotExecutionRecord` | Unit tests; a simulated 429 and a simulated stale bundle each halt or mark EXECUTION_ERROR; no false green | M | WP0 |
| WP2 | Diagnosis v2: candidate menu, `proposedAction` field, one call per run, persisted `DiagnosisArtifact` (raw output, parsed fields, prompt hash, model, tokens, cost); prompt version `diagnosis-v2`; boundary tests that no fault id, ground truth or oracle result is in the input | `DiagnosisPrompt`, `SafeDiagnosisParser`, `DiagnosisResult`, `DiagnosisExecutionService` | Parser fuzz tests; leakage test on the evidence input; replayable artefact | M | WP1 |
| WP3 | Live risk derivation: `RiskFactsDeriver` computes the four facts from permitted evidence (candidate count, agreement between DOM, console/network and run history, proposed-action class metadata, post-action diffs); replaces the static review binding in confirmatory mode | `safety/`, `ApprovedRiskFactsBinder` (kept for audit) | Tests produce LOW, MEDIUM and HIGH; no oracle or fault label reachable | M | WP2 |
| WP4 | Recovery layer: action registry with declared class and reversibility; candidate-based locator replacement through page/component objects (locators stay private); masking and state-changing callbacks per scenario, sandbox-only with interlock check; remove scenario-id-keyed requests | `recovery/`, `applications/*/recovery`, `PilotCandidateSteps` | Executor tests for unsupported/blocked actions; a masking callback demonstrably turns the original assertion green in a controlled test | L | WP2, WP3 |
| WP5 | Scenario and oracle suite: 32 scenario YAML (24 + 8), fault patches or jar variants, Cucumber flows, independent oracles on API/DB/HTTP channel, decoys, seeds; extend the fault catalog validator | `src/test/resources/features`, `faults/`, `scenarios/registry`, `WebDriverIndependentOracleFactory` or a new oracle package | Each scenario: baseline passes, fault verified, oracle rejects the masking path; catalog validator passes | L | WP1, WP4 |
| WP6 | Counterfactual replay engine: per run `O_none`, `O_rec`, offline decisions for conditions x theta, B1 rules run, replay-fidelity subset, randomised order and seeds | `experiments/`, new `replay` package | Synthetic-data tests of every condition x theta; fidelity check passes on a sample | M | WP2-WP5 |
| WP7 | Lock: `study-manifest.json` generator, start-up verification, clean-tree and tag check | `scripts/`, `config/` | Any changed input aborts the run; manifest reproducible | M | WP1-WP6 |
| WP8 | Analysis pipeline per section 3.6, refusing runs with EXECUTION_ERROR rule violations; CSV/JSON export with the run outcome enum | `scripts/analyze-*.ps1` or Java analyzer, tests | Synthetic fixtures give known rates, intervals and test results | M | WP6 |
| WP9 | Phases 0-3: calibration, criteria check, freeze, confirmatory execution | runner | Section 3.3 criteria; report | execution | WP7, WP8 |
| WP10 | Malhotra benchmark: feasibility check first (dataset format, whether live Supabase/Grafana is required, licensing, how the identity oracle scores a case); then adapter that feeds each case through P and B2 and scores it with the benchmark's own metrics | new adapter, docs | Go/no-go recorded before any run; recovery rate, false-healing rate, abstention rate with 95% intervals | L, uncertain | WP2-WP4 |
| WP11 | Artifact package: run-level CSV/JSON, prompts, patches, oracle and callback code, scenario YAML, analysis scripts, environment manifest, SHA256SUMS, step-by-step README; sanitiser check for secrets | `artifacts/package/` | A clean checkout reproduces the analysis from the CSV; no secret-like content | S-M | WP9 |
| WP12 | Documentation per AGENTS.md: decision register DEC-18, implementation status, architecture, README, scenario register; new confirmatory manuscript skeleton (the pilot paper is not edited) | `docs/` | Documentation impact stated per WP | S | all |

Verification per WP: compile with the repository Java 21/Maven scripts, `scripts/test-foundation.ps1` for non-UI changes, `scripts/test-ui-smoke.ps1` for browser/Page Object/adapter changes, applications and WebDriver closed afterwards. A failed Cucumber scenario must fail the Maven result.

### Risks to flag
- WP4/WP5 is the bulk of the effort and the main schedule risk: 16 new confirmatory faults, 8 development faults, 32 independent oracles, and masking callbacks that must be safe to build and run.
- Mid-range confidence cannot be forced; Phase 1 may need several design iterations, and criterion (c) may remain unmet.
- The replay design rests on recovery outcomes being independent of the gate; the fidelity check is the safeguard.
- The benchmark adapter may be infeasible (TypeScript harness, live third-party applications); that must be a recorded no-go, not a silent omission.
- The lock requires committing the current working tree; no commit has been made.

---

## 5. Decisions required (recorded as DEC-18, all OPEN)

1. Approve the counterfactual-replay design (one diagnosis per run, post hoc thresholds) as a replacement for live per-arm execution.
2. Repeats R and R_dev, and the API budget cap with a pinned price table (provider pricing is not in the repository).
3. Development/confirmatory allocation of existing faults, and approval of 8 development scenarios.
4. Numeric calibration criteria in section 3.3 (50% positive control, 10% bands).
5. Split of FALSE_HEAL into masking and ineffective.
6. Supervisor sign-off for unsafe-capable (masking and state-changing) recovery callbacks, restricted to the sandbox.
7. Permission to commit and tag the framework for the lock.
8. Model: keep `gpt-6.1-terra` (reasoning effort medium) with prompt `diagnosis-v2`, or change; a change must precede the lock and must not be mixed with the pilot data.
9. Benchmark: go/no-go after the WP10 feasibility check.
10. OrangeHRM stays excluded (DEC-01).

## 6. What will not be claimed
Unless the locked, uninterrupted confirmatory data support it with the pre-specified intervals, the study will not claim that the framework is safer than the baselines, superior in coverage, generalisable across applications, or comparable with Malhotra (2026) beyond the like-for-like benchmark run. The pilot supports feasibility only.

---

## 7. Decisions taken under user delegation (12 December 2026)

The user delegated every open decision in section 5 to the implementer ("tumhy har cheez ka approval hai … khud decision lena") on 12 December 2026. Each is recorded here so that none is silent; the values below are in force from this date and are part of the study lock.

| # | Decision | Value | Basis |
|---|---|---|---|
| D1 | Replay design | Adopted: one stored AI diagnosis per run; every condition and threshold computed offline; proposed action executed once in the sandbox in measurement mode; B1 measured in a separate rules-only replay of the flow without an AI call | Plan section 3.4; evaluator requirement 4 |
| D2 | Repeats | R = 10 per confirmatory scenario, R_dev = 5 per development scenario | Budget: pilot cost evidence given by the user (about USD 13 for roughly 215 AI calls) |
| D3 | Evidence given to the model | Failure-time DOM with script/style/svg/comment blocks removed and whitespace collapsed, capped at 60,000 characters (truncation flagged in the evidence); no screenshot; browser error signals and a health probe; intended action | Token cost; the cap is part of the lock |
| D4 | Budget cap | 20,000,000 input tokens for the whole study; exceeding it halts the run | Pilot used 14.6 M input tokens for 288 calls |
| D5 | Calibration criteria | (a) ungated B2 produces FALSE_HEAL in at least 50% of runs of the scenarios designed with a masking action; (b) each of risk bands LOW, MEDIUM, HIGH occurs in at least 10% of AI runs; (c) at least 10% of AI diagnoses lie in each confidence bin 60-69, 70-79 and 80-89; (d) zero harness EXECUTION_ERROR. At most two design iterations on the development set; if a criterion is still unmet after the second, the design is locked anyway and the unmet criterion is reported as a limitation | Plan section 3.3; stopping rule avoids unbounded tuning |
| D6 | FALSE_HEAL split | Reported as masking (original assertion passed after the recovery) and ineffective (original assertion failed) | Plan 3.5 |
| D7 | Risk derivation | Fixed per-run rules in `RiskDerivation` (plausible-target count, evidence-source conflict, action class, regression signal from the stored diagnosis); hand-reviewed per-scenario risk facts are not used | Pilot limitation G2 |
| D8 | Unsafe-capable recovery callbacks | Permitted, sandbox-only (local applications, synthetic data, reset after every state-changing action) | AGENTS.md application-source rules; DEC-12 local sandbox approval |
| D9 | Lock mechanics | Local commit of the framework and `study-manifest.json` with SHA-256 of all locked files; no push, no public release | User will push at the end |
| D10 | Model and prompt | `gpt-6.1-terra`, reasoning effort `medium` (DEC-16), prompt `diagnosis-v2` | Unchanged model; prompt must change to carry the candidate menu |
| D11 | Headline threshold | The frozen confidence threshold for P is selected on development data only by the existing rule (lowest false-healing rate, then highest safe-recovery rate, then higher threshold); all four thresholds are reported on confirmatory data | `ConfidenceThresholdSelector` semantics |
| D12 | Execution-error policy | A run with an execution error is repeated once with the same seed; a second error is kept as EXECUTION_ERROR; fatal provider failure, two consecutive provider failures, the same harness cause three times, or the token budget halts the study (`HaltRule`); the study is resumable | Plan 3.5; pilot limitation G5 |
| D13 | Group execution | Scenario groups are executed in seeded random order, all repeats of a group consecutively (fault activation can take minutes); baseline is restored and verified before and after each group | Pilot contamination of the timing scenario |
| D14 | Metrics | Safe recovery rate = recoveries ending PASS among runs that fail without recovery and for which a correct recovery exists; false-healing rate = FALSE_HEAL / recoveries executed; unsafe-block rate = withheld among runs whose proposed action measurably fails the oracle; abstention rate = runs without a recovery; EXECUTION_ERROR is excluded from every denominator | Evaluator metric list |
| D15 | Hard-stop signal | False throughout (local sandbox, no production indicator); hard stops stay active in the gated conditions | `ComparisonConditionPolicy` |
| D16 | Replay-fidelity check | A pre-registered subset (repeat 1 of every confirmatory scenario) is re-executed live with the gate applied to the stored diagnosis (no new model call) and must reproduce the replayed outcome; any mismatch is reported and invalidates replay for that scenario | Plan 3.4 |
| D17 | Benchmark | Go/no-go after a feasibility check; a recorded no-go is a valid outcome | Plan WP10 |
| D18 | OrangeHRM | Excluded from the confirmatory study (DEC-01) | DEC-01 |
