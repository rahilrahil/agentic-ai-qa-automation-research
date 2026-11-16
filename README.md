# Agentic AI QA Automation Research

Private research workspace for the agentic AI-based QA automation study.

## Included in this repository

- The Selenium, JUnit 5 and Cucumber automation framework in `framework/`.
- Reusable PowerShell scripts to start and stop the selected research applications.
- Framework documentation, test scenarios and configuration.

## Kept local (not committed)

`applications/`, `_downloads/`, `runtime/` and `logs/` are intentionally excluded. They contain downloaded third-party applications, dependency folders, databases and generated runtime files. This avoids uploading large or machine-specific data, while the setup instructions remain in [the framework README](framework/README.md).

## Application selection

Use the single master configuration file:

`framework/src/main/resources/framework.properties`

Set `execution.applications` to `ORANGE_HRM`, `JUICE_SHOP`, or both, then follow the start and test commands in the framework README.

For the complete local workflow—from selecting applications to opening URLs, running visible browser automation, checking results and safely stopping services—read the [local applications and automation runbook](framework/RUNBOOK.md).
