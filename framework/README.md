# Agentic AI QA Research Framework

This project is the shared Java 21, Selenium 4, JUnit 5 and Cucumber framework for OrangeHRM and OWASP Juice Shop. The completed foundation, controlled fault boundary, evidence budget, scenario/repeat records, dataset separation, AI client boundary, environment reset and local-source boundary are implemented. Full pilot execution, risk/recovery decisions and held-out experiments remain later research stages.

## Design rules

- Shared browser, configuration, scenario and reporting contracts are implemented once.
- Application code is separated under `applications/orangehrm` and `applications/juiceshop`.
- UI feature files are separated under `features/ui/orangehrm` and `features/ui/juiceshop`; shared Java steps remain reusable.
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

From any PowerShell location, use this single command to start the default two-application setup:

```powershell
cd "C:\Users\Raheel.ahmed\Documents\Codex\2026-11-07\ac\work\research-apps"; .\start-research-apps.ps1
```

With the default selection, the local URLs are:

- OrangeHRM: `http://localhost:8080/orangehrm/`
- OWASP Juice Shop: `http://localhost:3000/`

To start one application, change only `execution.applications` in `framework.properties` to `ORANGE_HRM` or `JUICE_SHOP`, then run the same command. Stop the services selected in that setting with:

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

Compile and package without UI tests:

```powershell
& .\scripts\build.ps1
```

## Configuration

All non-secret runtime configuration is in `src/main/resources/framework.properties`. Override any listed key with a matching Java system property. The ignored `config/framework.local.properties` file supplies local credentials, and the four credential environment variables can override it. `ORANGEHRM_BASE_URL` and `JUICESHOP_BASE_URL` are the supported environment-variable URL overrides.

`execution.applications` is the single selection control for the local lifecycle and UI suite. Set it to `ORANGE_HRM`, `JUICE_SHOP`, or `ORANGE_HRM,JUICE_SHOP`. The UI script starts only the selected application services, waits only for their URLs, executes only their tagged scenarios, and stops only those services.

For visible Chrome runs, `runtime.maximize=false` uses the fixed `runtime.windowWidth` and `runtime.windowHeight` viewport. Set `runtime.maximize=true` to call Selenium's browser maximize operation instead. Keep `runtime.headless=false` when you want to watch the browser.

## Current research boundary

The scenario register contains the development-only cases used by Card 34: one case for each committed controlled fault variant, covering both applications and all four scored categories. They are not pilot or held-out research cases. Run `scripts/verify-development-cases.ps1` to validate the register, patch boundaries and framework tests without activating a fault. Modules for evidence, agent, safety, recovery, oracle, experiments and reporting expose contracts only so later cards can be added without restructuring the foundation.

The approved applications, archive checksums, licences, local-operation details and baseline-restoration status are recorded in [the application baseline manifest](docs/application-baseline-manifest.md). The proposal-rule mapping and supervisor-decision record are maintained in [the research decision register](docs/research-decision-register.md). Read [the source-control and fault-isolation policy](docs/source-control-and-fault-isolation.md) before any application-source change.

## Private AI configuration

The framework reserves `config/ai.properties` for the future approved AI diagnosis client. Create it locally by copying the committed template; the real file is ignored by Git:

```powershell
Copy-Item .\config\ai.properties.example .\config\ai.properties
```

The committed template records the current model decision: OpenAI `gpt-6.1-terra` with `medium` reasoning effort. Enter only the API key in `config/ai.properties`; do not place it in `framework.properties`, feature files, Java code or Git. Timeout, the approved 20-second diagnosis deadline, one technical retry, response limit, current funding limit and usage-log path are explicit in the same ignored file. Each attempted call writes a redacted JSONL usage record without the API key or prompt content.

