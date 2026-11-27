# Implementation Status

This document records exactly what this implementation batch completes and what remains blocked by later research stages or supervisor confirmation.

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

- One Java 21 Maven project shared by OrangeHRM and OWASP Juice Shop.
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
- Evidence, agent, safety, recovery, oracle, experiment and reporting boundaries are defined as contracts only.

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

## Cards 19, 21, 22 and 35 - pilot prerequisites

Implemented foundation:

- FourFactorRiskRubric and RiskAssessment validate the four 0–2 factors, calculate the approved bands and return UNKNOWN when supporting evidence is missing.
- BoundedRecoveryExecutor limits recovery to one approved locator/timing action and enforces the 10-second timing boundary, LOW-risk gate and one-action hard stop.
- IndependentOracleRegistry keeps fixed scenario checks separate and preserves UNKNOWN when no independent check is available.
- PilotExecutionCoordinator accepts pilot slots only and persists five independent repeat records per supplied slot.

Still required before these cards can be marked Done:

- Connect risk scores to the stored run/result schema.
- Connect recovery to real locator uniqueness, readiness retry, verifier and independent oracle callbacks.
- Add application-specific independent oracles for every primary scenario.
- Execute the pilot with real approved cases and record reset success, oracle outcomes, evidence availability, incomplete causes, false-healing rates and threshold coverage.
