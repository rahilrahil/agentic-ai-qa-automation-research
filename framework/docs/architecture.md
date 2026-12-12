# Shared Architecture

## Dependency direction

Application adapters depend on shared browser and model contracts. Shared modules never import application-specific pages. Research modules depend on shared data models, which prevents OrangeHRM or Juice Shop details from leaking into the future safety policy.

```mermaid
flowchart TD
    BDD[Shared Cucumber steps and hooks] --> Catalog[Application catalog]
    Catalog --> Orange[OrangeHRM adapter]
    Catalog --> Juice[Juice Shop adapter]
    Orange --> OrangePages[OrangeHRM pages and components]
    Juice --> JuicePages[Juice Shop pages and components]
    BDD --> Core[Shared config, browser lifecycle and scenario context]
    Research[Evidence, agent, safety, recovery, oracle and reporting contracts] --> Core
```

The diagram shows dependency direction only. The research contracts do not currently call an application adapter or contain an implementation that can inspect application-specific locators.

## Application boundary

Each application owns its pages, reusable components and workflows. Cucumber steps select an application adapter and invoke the same user-intent contract for baseline readiness, login, authenticated-state verification, a non-destructive basic flow, logout and logged-out verification. OrangeHRM implements the basic flow through the PIM employee list; Juice Shop implements it through product search. This boundary keeps step text readable and prevents raw Selenium locators from spreading across the framework.

Credentials are resolved from the ignored local research-account properties file or environment variables. The tracked master file contains no credential values. The framework redacts credentials from diagnostic output and test reports. Shared explicit waits and DOM-event actions handle reusable browser mechanics; application components retain only application-specific selectors and behavior.

AI-client credentials remain outside `FrameworkConfig`: `framework/config/ai.properties` is a local ignored file, while `ai.properties.example` documents its committed format. `AiConfigurationLoader` validates the file, `OpenAiResponsesClient` enforces the approved timeout/deadline/retry/body limits, and `AiConfiguration` redacts its API key in textual diagnostics. Malformed or unavailable responses become explicit abstentions.

## Execution selection boundary

`execution.applications` in the master `framework.properties` is the default source of truth for local execution. `RESEARCH_APPLICATIONS` is a temporary process-level override consumed by both Java configuration and the PowerShell server lifecycle. The same selected set drives server lifecycle, readiness checks and Cucumber application tags, so matrix runs can select the application for each scenario without editing the tracked properties file.

## Research boundary

The evidence, agent, safety, recovery, oracle, experiment and reporting packages currently contain interfaces only. Their contracts document the intended separation but do not make unapproved research decisions. Implementations will be added after the relevant supervisor-confirmation cards are resolved.

## Scenario register boundary

The register loader and validator implement card 14's structure and quality controls. The included records are development-only schema examples. Pilot and held-out records will be created only after counts, allocation, fault catalogues and reset rules are approved.

## Baseline and fault-isolation boundary

The framework repository intentionally excludes downloaded application installations and their runtime state. Their approved version, archive checksum, licence, local operation and restoration status are recorded in the application baseline manifest. Before a controlled application-source fault is created, the application must have a separately versioned clean baseline and a fault-specific branch or patch identifier. The diagnosis agent never receives the fault identifier, expected label or independent oracle result.


## Confirmatory-study boundary

The confirmatory study lives in `com.raheel.agenticqa.confirmatory` and depends on the framework core only through its public types (driver factory, configuration, safety rubric, comparison conditions). Direction of dependency: scenarios (per application) -> confirmatory contracts -> core; the core never depends on the study. A scenario implements `ConfirmatoryScenario` and owns its fault verification, flow, candidate-action menu, original assertion and independent oracle. Browser Page Objects used by flows stay under `applications/<app>/`; oracles and assertions never live in Page Objects. The study runner keeps evidence collection, the single AI diagnosis, risk derivation (`RiskDerivation`), execution of the proposed action, and the oracle as separate steps; every condition (P, P_RISK, P_CONFIDENCE, B2, B1) and every threshold is computed offline from the stored run by `ReplayPolicy`/`ReplayBuilder`. The diagnosis agent never receives the fault id, category, oracle result or expected diagnosis; fault control is a process-local call. Application faults (source variants, proxy rules) are applied behind `FaultController` by `scripts/confirmatory/petclinic/fault-control-petclinic.ps1` (PetClinic, via `ScriptFaultController`) and by `JuiceShopFaultController` (Juice Shop, in Java after the antivirus blocked the earlier script); `StudyFaultController` routes each fault id to its application; infrastructure and timing faults use `tools/FaultProxy.java` and never change application source. `StudyManifest` locks every file that could change a result and the runner refuses to start on any mismatch.
