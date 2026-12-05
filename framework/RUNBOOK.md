# Local Applications and Automation Runbook

This guide runs the existing OrangeHRM and OWASP Juice Shop baseline applications, then executes the current Selenium/Cucumber smoke automation. Run every command in PowerShell.

Before an authenticated run, copy `framework/config/framework.local.properties.example` to
`framework/config/framework.local.properties` and enter the local synthetic-account credentials.
That file is ignored by Git. The four application-specific credential environment variables may
be used instead.

## 1. Open the research root

```powershell
Set-Location "C:\Users\Raheel.ahmed\Documents\Codex\2026-11-07\ac\work\research-apps"
```

The framework is in `framework`, but application start and stop commands must be run from this research-root folder.

## 2. Confirm the local setup is present

The private repository intentionally excludes the downloaded applications and runtime bundle. This runbook therefore assumes these local folders already exist:

```text
applications\orangehrm-5.9
applications\juice-shop-20.3.0
runtime\xampp
runtime\node-v26.8.1
runtime\jdk-21
runtime\maven-3.9.16
```

If any are missing, do not run the automation. Obtain the approved local research setup bundle first; a Git clone alone does not contain third-party applications, databases or runtimes.

## 3. Choose which applications to run

Open `framework\src\main\resources\framework.properties` and set the one central selection setting:

```properties
# Both applications
execution.applications=ORANGE_HRM,JUICE_SHOP

# OrangeHRM only
execution.applications=ORANGE_HRM

# Juice Shop only
execution.applications=JUICE_SHOP
```

Keep `runtime.headless=false` to see Chrome. Use `runtime.maximize=true` to maximize Chrome, or keep it `false` to use the configured fixed window dimensions.

## 4. Optional: start the selected applications and inspect them

```powershell
.\start-research-apps.ps1
```

Open the selected URL or URLs in your browser:

- OrangeHRM: `http://localhost:8080/orangehrm/`
- OWASP Juice Shop: `http://localhost:3000/`

Wait until each selected application is reachable before continuing. Application service logs, if needed for troubleshooting, are in `logs\` at the research root. Skip this section when using the recommended smoke command below; it starts and stops the selected services automatically.

## 5. Run automation

### Recommended: one-command baseline smoke run

This is the normal command. It verifies the selected application baselines, starts the selected services, runs the selected UI smoke scenarios, stops the services and restores the clean baseline automatically.

```powershell
& .\framework\scripts\test-ui-smoke.ps1
```

The currently implemented smoke flow is:

- OrangeHRM: baseline readiness, login, open the PIM employee list, verify it and log out.
- OWASP Juice Shop: baseline readiness, login, search for Apple products, verify results and log out.

### Run the Juice Shop checkout pilot candidate

This is a separate pilot-candidate flow and is not included in the baseline smoke command. Start Juice Shop, then run from the `framework` folder with the pinned JDK and Maven:

```powershell
$env:JAVA_HOME = "..\runtime\jdk-21"
& ..\runtime\maven-3.9.16\bin\mvn.cmd -Dtest=JuiceShopCheckoutIT test
```

It creates a fresh account and address for each run, uses the synthetic card values in `framework.properties`, verifies order completion, and appends the non-secret account record to `framework\test-data\test-users.xlsx`. Stop the applications after inspection with `..\stop-research-apps.ps1`.

### Run the frozen pilot in a clean authoritative directory

The frozen pilot runner executes the registered candidates five times each. Its output directory must be new or empty; this prevents old and new records from being mixed:

```powershell
$pilotOutput = "artifacts/results/pilot-run-2026-12-02"
mvn -q -Dtest=PilotRepeatExecutionIT "-Dpilot.outputDirectory=$pilotOutput" test
powershell -ExecutionPolicy Bypass -File scripts/audit-pilot-feasibility.ps1 `
  -ResultsDirectory $pilotOutput `
  -FullResultsDirectory (Join-Path $pilotOutput "full")
```

A non-empty directory causes a fail-fast error rather than an overwrite. Run this only after both applications and the approved pilot fault/reset prerequisites are available.

### Keep applications open after the run

Use this only when you want to inspect the applications after the test:

```powershell
& .\framework\scripts\test-ui-smoke.ps1 -KeepServersRunning
```

When finished inspecting, stop and restore the selected applications yourself:

```powershell
.\stop-research-apps.ps1
.\restore-research-app-baselines.ps1 -Mode Restore
```

### Run non-browser foundation checks only

```powershell
& .\framework\scripts\test-foundation.ps1
```

## 6. Check results

The PowerShell command and Maven output show pass/fail status. Detailed Maven UI test output is stored here:

```text
framework\target\failsafe-reports\
```

Failure screenshots are stored here when a scenario fails:

```text
framework\artifacts\screenshots\
```

## 7. Stop applications after manual use

If applications were started manually or kept open, always stop the selected applications before finishing:

```powershell
.\stop-research-apps.ps1
```

For a baseline-only run, also restore and verify the clean application baselines:

```powershell
.\restore-research-app-baselines.ps1 -Mode Restore
```

## Troubleshooting

| Problem | First check |
| --- | --- |
| Application URL does not open | Run `.\start-research-apps.ps1` again and inspect `logs\`. |
| Automation refuses to start | Run `.\restore-research-app-baselines.ps1 -Mode Prepare`; it reports an unclean or incorrect application baseline. |
| Browser does not appear | Confirm `runtime.headless=false` in `framework.properties`. |
| Only one app should run | Check that `execution.applications` contains only the desired application name. |
| Test fails | Read `framework\target\failsafe-reports\` and any screenshot in `framework\artifacts\screenshots\`. Do not change the application source while running the baseline smoke suite. |

Do not use the baseline smoke command while a controlled fault branch or unsaved application change is active. It deliberately restores the selected applications to their baseline state after the run.
