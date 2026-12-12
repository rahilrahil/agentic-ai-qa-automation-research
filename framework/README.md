# Agentic AI QA Research Framework

This project is a shared Java/Selenium 4, JUnit 5 and Cucumber framework for OrangeHRM, OWASP Juice Shop and Spring PetClinic. The supervisor-approved study scope is Juice Shop 20.3.0 and Spring PetClinic; OrangeHRM remains in the repository but is withdrawn from this study. Java 21 bytecode compatibility is retained; the runtime Java version is reported as environment metadata. A corrected 360-entry comparison matrix is being prepared and requires the researcher's explicit approval before live execution.

## Design rules

- Shared browser, configuration, scenario and reporting contracts are implemented once.
- Application code is separated under `applications/orangehrm`, `applications/juiceshop` and `applications/petclinic`.
- UI feature files are separated by application; shared Java steps remain reusable.
- Page Objects compose small UI components; step definitions never contain raw Selenium locators.
- Assertions and independent research oracles do not belong in Page Objects.
- Comments explain intent, safety boundaries or non-obvious design decisions rather than repeating code.
- Credentials are kept in the ignored `config/framework.local.properties` file (copy `framework/config/framework.local.properties.example`) or supplied through `ORANGEHRM_USERNAME`, `ORANGEHRM_PASSWORD`, `JUICESHOP_USERNAME` and `JUICESHOP_PASSWORD`. They must never be written to Git, logs or reports.

## Commands

For the complete start-to-finish process, including working-directory rules, single-application runs, results and troubleshooting, read [the local applications and automation runbook](RUNBOOK.md).

## Run local applications directly

From the `research-apps` root, start the applications selected by `execution.applications` in `src/main/resources/framework.properties`:

```powershell
.\start-research-apps.ps1
```

From any PowerShell location, use this single command to start the applications selected in `framework.properties`:

```powershell
cd "C:\Users\Raheel.ahmed\Documents\Codex\2026-11-07\ac\work\research-apps"; .\start-research-apps.ps1
```

The current `framework.properties` selection is `SPRING_PET_CLINIC`, so its local URL is:

- Spring PetClinic: `http://localhost:8090/`

For both approved research applications, set `execution.applications=JUICE_SHOP,SPRING_PET_CLINIC`. Their local URLs are Juice Shop `http://localhost:3000/` and Spring PetClinic `http://localhost:8090/`. To start a single application, set one enum value in the same property. Stop the selected services with:

```powershell
.\stop-research-apps.ps1
```

Run all non-UI foundation tests:

```powershell
& .\scripts\test-foundation.ps1
```

Run both local UI smoke tests. The script starts the local applications and stops them afterward unless `-KeepServersRunning` is supplied:

```powershell
& .\scripts\test-ui-smoke.ps1
```

Before it starts services, this baseline-only smoke script verifies that every selected application is at its recorded Git baseline tag with no local changes. When the script stops the services, it restores and verifies those same baseline tags. Do not use it while a controlled fault branch or unsaved application edit is active. To perform only the explicit checks or restore, use:

```powershell
.\restore-research-app-baselines.ps1 -Mode Prepare
.\restore-research-app-baselines.ps1 -Mode Restore
```

The UI suite covers baseline availability plus login, logout and one non-destructive basic flow for each application. Credentials are read from the ignored local configuration or environment variables; the framework redacts them from diagnostic output and test reports.

For a cold OrangeHRM start, the smoke script accepts a startup window up to 120 seconds: `& .\scripts\test-ui-smoke.ps1 -StartupTimeoutSeconds 120`. Each HTTP readiness request allows ten seconds for the PHP page to respond.

The complete Juice Shop checkout is a pilot-candidate flow, not part of the baseline smoke suite. Run it only after Juice Shop is available:

```powershell
$env:JAVA_HOME = "..\\runtime\\jdk-21"
& ..\\runtime\\maven-3.9.16\\bin\\mvn.cmd -Dtest=JuiceShopCheckoutIT test
```

The independent generated registration form journey and its smaller form-ready and submit scenarios can be run after starting Juice Shop:

```powershell
& ..\\runtime\\maven-3.9.16\\bin\\mvn.cmd -Dtest=JuiceShopRegistrationIT test
```

Each successful submission creates a fresh account and appends its non-secret identity to `test-data/test-users.xlsx`; the runner writes Cucumber and per-scenario evidence under `artifacts/results/`.

For OrangeHRM, run the generated employee form journey and its separate form-ready and submission scenarios after starting the local application:

```powershell
& ..\runtime\maven-3.9.16\bin\mvn.cmd -Dtest=OrangeHrmEmployeeCreationIT test
```

Submitted scenarios generate a new employee name and ten-character ID, then check that the saved personal-details page contains that name. These runs create real records in the local research database and are separate from the frozen fault pilot dataset.

The flow searches Apple products, opens the selected product detail, adds it to the basket, creates a new generated account, signs in, creates a generated delivery address, selects standard delivery, uses the synthetic card values in `framework.properties`, places the order and verifies the completion page. The generated email and non-secret audit fields are appended to `test-data/test-users.xlsx`; passwords and security answers are never stored.

Compile and package without UI tests:

```powershell
& .\scripts\build.ps1
```

## Configuration

All non-secret runtime configuration is in `src/main/resources/framework.properties`. Override any listed key with a matching Java system property. The ignored `config/framework.local.properties` file supplies local credentials, and the four credential environment variables can override it. `ORANGEHRM_BASE_URL` and `JUICESHOP_BASE_URL` are the supported environment-variable URL overrides.

`execution.applications` is the default selection control for the local lifecycle and UI suite. Set it to `ORANGE_HRM`, `JUICE_SHOP`, `SPRING_PET_CLINIC`, or a comma-separated selection. For a temporary matrix or single-command selection, set `RESEARCH_APPLICATIONS` to the same value; Java configuration and the PowerShell lifecycle then use the same application set without editing the tracked properties file. The UI script starts only the selected application services, waits only for their URLs, executes only their tagged scenarios, and stops only those services.

For visible Chrome runs, `runtime.maximize=false` uses the fixed `runtime.windowWidth` and `runtime.windowHeight` viewport. Set `runtime.maximize=true` to call Selenium's browser maximize operation instead. Keep `runtime.headless=false` when you want to watch the browser.

To use a separately installed, version-pinned Chrome executable without changing the system browser, set the optional `RESEARCH_CHROME_BINARY` environment variable to its full `chrome.exe` path. The selected binary must match the Chrome version recorded in `src/main/resources/environment.properties`; the environment manifest still verifies the observed browser and driver versions on startup. Leave the variable unset to use the normal system Chrome installation.

Checkout card values are configuration-owned under `testData.juiceShop.*`. The configured number is synthetic Juice Shop test data and is not written to logs or the user workbook.

## Comparison matrix approval gate

The current proposed design is 5 comparison conditions × 4 confidence thresholds × 6 scenarios × 3 repeats = 360 entries. The proposed six-case map uses three Juice Shop scenarios (locator, timing and regression) plus three PetClinic scenarios (locator, environment and regression), so all four failure categories are represented across the matrix. The researcher must review and approve the exact scenario mix before any live matrix run.

Use `-PlanOnly` to validate the plan without launching browsers, calling the AI API or creating execution records:

```powershell
pwsh -NoProfile -File .\scripts\run-comparison-matrix.ps1 `
  -OutputDirectory artifacts/results/pre-matrix-plan-audit `
  -ReviewMap config/comparison-review-map-360.properties `
  -Dataset pilot -ScenarioPermitted -HardStop:$false -PlanOnly
```

Live execution of this 360-entry map is blocked unless `-ResearchMatrixApproved` is supplied after the researcher explicitly approves the scenario set and matrix launch. Do not use that switch before approval.

## Analyzing a completed 360-record matrix

`scripts/analyze-comparison-matrix.ps1` validates and analyzes only complete `pilot-execution-v3` records and refuses partial or off-design data. It reads one directory that contains a `full/` folder holding all 360 records. The corrected study keeps Juice Shop and PetClinic in separate result directories, so copy both `full/` folders into one scratch directory first (copy, never move; the originals stay untouched), then run:

```powershell
.\scripts\analyze-comparison-matrix.ps1 -MatrixDirectory <merged-directory> `
  -ReportPath artifacts/comparison-matrix-analysis-v3-corrected.json `
  -SupplementPath artifacts/comparison-matrix-supplement-v3-corrected.csv
```

Pass explicit `-ReportPath` and `-SupplementPath` values: the defaults overwrite `artifacts/comparison-matrix-analysis.json`, which holds the superseded legacy analysis. AI-condition records whose provider call failed (for example HTTP 429) carry no diagnosis and measure the API, not the condition: the analyzer warns about them, lists `apiOutcome` in the supplement, and refuses to analyze them when `-RequireAllAiDiagnosed` is passed. Use that switch for any result you intend to report. The report contains per-condition and per-threshold counts, Cochran's Q and ten exact McNemar tests with Holm correction; the CSV is the sanitized run-level supplement.

## Confirmatory study

The clean confirmatory study is driven by `scripts\confirmatory\run-study.ps1` (profile `confirmatory-study`, class `ConfirmatoryStudyIT`). Commands: `PREFLIGHT` (one API call, halts on provider failure), `AUDIT` (runs every candidate action of the selected scenarios against the live app without any AI call), `LOCK` (writes `artifacts/confirmatory/study-manifest.json` and its SHA-256; requires a clean git tree), `RUN` (the confirmatory phase refuses to start unless `-Manifest` matches the live state; resumable), `FIDELITY` and `ANALYZE`. The script runs on the pinned Chrome for Testing build under `runtime\chrome-for-testing`. Plan, decisions and scenario catalogues: `docs/confirmatory-study-plan.md`, `docs/confirmatory-scenarios-petclinic.md`, `docs/confirmatory-scenarios-juice.md`. The pilot dataset is preserved unchanged under `artifacts/historical`.

## Current research boundary

The scenario register contains the development-only cases used by Card 34: one case for each committed controlled fault variant, covering both applications and all four scored categories. They are not pilot or held-out research cases. Run `scripts/verify-development-cases.ps1` to validate the register, patch boundaries and framework tests without activating a fault. Modules for evidence, agent, safety, recovery, oracle, experiments and reporting expose contracts only so later cards can be added without restructuring the foundation.

Current source-fault artifacts are kept in `framework/faults/`, outside the two application baseline repositories. Only the two locator patch files are currently present; the maintained development-case verification intentionally fails until the remaining six variants are restored. Do not treat a baseline UI run as a pilot repeat.

The approved applications, archive checksums, licences, local-operation details and baseline-restoration status are recorded in [the application baseline manifest](docs/application-baseline-manifest.md). The proposal-rule mapping and supervisor-decision record are maintained in [the research decision register](docs/research-decision-register.md). Read [the source-control and fault-isolation policy](docs/source-control-and-fault-isolation.md) before any application-source change.

## Private AI configuration

The framework reserves `config/ai.properties` for the future approved AI diagnosis client. Create it locally by copying the committed template; the real file is ignored by Git:

```powershell
Copy-Item .\config\ai.properties.example .\config\ai.properties
```

The committed template records the current model decision: OpenAI `gpt-6.1-terra` with `medium` reasoning effort. Enter only the API key in `config/ai.properties`; do not place it in `framework.properties`, feature files, Java code or Git. Timeout, the approved 20-second diagnosis deadline, one technical retry, response limit, current funding limit and usage-log path are explicit in the same ignored file. Each attempted call writes a redacted JSONL usage record without the API key or prompt content.

## Scenario evidence and logs

Every `@ui` Cucumber scenario writes persistent evidence to `artifacts/results/<scenario>/<run-id>/`:

- `events.jsonl` contains ordered scenario boundaries, browser navigation, locator lookups, clicks, input/clear actions and browser errors.
- `scenario-result.json` contains final status, duration and linked screenshot/event paths.
- UI runners also create Cucumber JSON and JUnit reports in `artifacts/results/`.
- Failure screenshots remain in `artifacts/screenshots/` and are linked from the scenario result when a browser is available.

Passwords, API keys, tokens, cookies and card numbers are redacted. Injected-fault metadata, ground truth and independent-oracle outcomes are excluded from the agent-visible evidence. These artifacts are the later diagnosis/recovery input boundary; the two-check diagnostic budget remains enforced by `EvidenceCheckBudget`.

## Authoritative pilot output boundary

Pilot repeats must use a new, empty output directory. The repeat runner refuses a non-empty directory so historical runs cannot be mixed with the current pilot dataset:

```powershell
$pilotOutput = "artifacts/results/pilot-run-2026-12-02"
mvn -q -Dtest=PilotRepeatExecutionIT "-Dpilot.outputDirectory=$pilotOutput" test
```

The runner keeps basic repeat records at the selected directory, expanded `pilot-execution-v1` records in its `full` subdirectory, and one Cucumber JSON file per scenario/repeat in `cucumber-pilot-repeat`. Do not overwrite an earlier result directory; choose a new directory and record its path in the audit report.

