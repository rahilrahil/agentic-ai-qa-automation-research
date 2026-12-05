# Research Decision Register and Proposal Traceability

## Record purpose

This register links proposal rules to implementation, verification and later research evidence. It records only decisions evidenced by the approved Trello cards, the user-provided project decisions, and the proposal. A missing exact value is recorded as missing; it is not inferred.

## Decision register

| ID | Decision or rule | Current record | Source | Freeze point | Impact / follow-up |
| --- | --- | --- | --- | --- | --- |
| DEC-01 | Study applications | OrangeHRM Open Source 5.9 and OWASP Juice Shop 20.3.0 are approved. | S01, marked Done on Trello | Before scenario design | Record versions, archives and baseline checksums in the application manifest. |
| DEC-02 | Shared framework | One Java/Selenium/Cucumber framework serves both applications through application boundaries. | S02, marked Done on Trello | Architecture stage | Card 04 remains in progress until its acceptance criteria are verified. |
| DEC-03 | Browser and environment | Chrome on Windows is approved. The exact Chrome, driver and Java versions have not yet been recorded in a frozen evaluation record. | S03, marked Done on Trello; current framework configuration | Before held-out evaluation | Record actual versions immediately before the evaluation freeze. |
| DEC-04 | AI model and fixed settings | OpenAI Responses API with `gpt-5.6-luna` and medium reasoning effort is selected. The API key remains in a local ignored file. Timeout, maximum response size, supported randomness/seed settings and prompt version remain to be recorded before live agent execution and frozen before held-out evaluation. | User decision, 16 November 2026 (original `gpt-6.1-terra`); local config and pilot-freeze-record confirmed `gpt-5.6-luna` by 27 November 2026 — see change-control entry 2026-11-27-DEC-04; S04 marked Done on Trello | Before live agent implementation / held-out evaluation | Do not invent unsupported model settings. Record remaining operational values and the prompt version before the live client is enabled. |
| DEC-05 | Evidence sources and two-check rule | Supervisor confirmed proposal-listed evidence only and a maximum of two additional checks from the predefined internal tool list. | S05 supervisor reply; proposal section 4 | Before evidence/diagnosis implementation | Evidence and diagnosis implementation must enforce this boundary. |
| DEC-06 | Scenario repetitions | Each scenario will be started through the automated runner and executed five times; every run must retain a separate result. | User decision | Before pilot | Record the repeat count in the final scenario register and run records. |
| DEC-07 | Dataset separation | Development, pilot and held-out cases must remain separate. | S07, marked Done on Trello; proposal sections 5 and 6 | Before pilot | Keep development-only records distinct from future research cases. |
| DEC-08 | Four failure categories | Supervisor confirmed UI locator changes, configurable timing delays, controlled environment/service faults and intentional application-behaviour defects; fault, ground truth and oracle remain hidden from the diagnosis agent. | S08 supervisor reply | Before fault injection | Every fault must use one controlled cause and an independent oracle. |
| DEC-09 | Environment failures and reset | Environment failures include infrastructure/session/browser failures without product-behaviour change. Each run must begin from a clean, normal state. | User decision | Before pilot | Define application-specific reset and pre-run verification procedures. |
| DEC-10 | Confidence threshold | 80% is the proposed minimum for recovery recommendations, subject to pilot validation and freeze before held-out testing; recovery also requires Low risk and all safety conditions. | S10 supervisor reply | Before held-out testing | Below the frozen threshold, the agent abstains from automatic recovery. |
| DEC-11 | API funding | Start with a USD 10 top-up and add funds if needed. No fixed technical API limit or exact model pricing is recorded. | User decision | Operational monitoring | Track actual API cost and usage when an approved AI client is implemented. |
| DEC-12 | Local source and data boundary | Local open-source applications, controlled research-only source changes and synthetic data are approved. | S12, marked Done on Trello | Before fault injection | Do not use production, employer, customer or confidential data. |
| DEC-13 | Local research-account configuration | Credentials are supplied through the ignored local properties file or application-specific environment variables. The tracked master properties file contains no credential values; diagnostics and reports redact them. | Card 02 follow-up implementation, 27 November 2026 | Before UI execution | Keep credentials centralised in the local configuration boundary; do not copy them into feature files, steps or code. |
| DEC-14 | Pilot candidate retention | All 10 records in the pilot-scenario register are retained: five OrangeHRM candidates and five Juice Shop candidates. They are pilot candidates, not held-out cases. | User decision, 27 November 2026 | Before pilot execution | Implement and verify each retained fault, reset procedure and independent oracle before execution; freeze membership and repeats before held-out testing. |
| DEC-15 | Pilot freeze record | Pilot membership, scenario/variant mapping, five-repeat plan, separation rule, evidence boundary, current AI settings and application baseline hashes are recorded in `docs/pilot-freeze-record.md`. | User decision and implementation record, 27 November 2026 | Before pilot execution | Final confidence threshold remains unfrozen until pilot measurements; fault, recovery, oracle and reset execution evidence is still required. |

## Proposal traceability map

| Proposal reference | Requirement | Current implementation location | Verification / evidence | Status |
| --- | --- | --- | --- | --- |
| Sections 1 and 3 | One bounded shared framework for two applications | `framework/src/main/java/com/raheel/agenticqa`, application adapters and BDD structure | Architecture document; UI smoke suite | Foundation implemented; Card 04 in progress |
| Section 3 | Java, Selenium and repeatable browser automation foundation | `framework/pom.xml`, browser core and scripts | `framework/scripts/test-foundation.ps1`, `framework/scripts/test-ui-smoke.ps1` | Foundation implemented; Card 05 in progress |
| Section 4 | Configuration and credential redaction | `framework.properties`, ignored local config, `ConfigLoader`, `CredentialsProvider` | Configuration and credential tests | Local account configuration implemented; AI-specific values remain in the separate AI config boundary |
| Section 4 | Evidence package and maximum two checks | Evidence contracts only | No production evidence test | Blocked by DEC-05 |
| Section 4 | Risk, confidence, hard stops and abstention | Safety contracts only | No production safety test | Deferred; DEC-10 remains pending |
| Section 4 | Independent postcondition oracle | Oracle contracts only | No production oracle test | Deferred to later stage |
| Section 5 | Four reproducible failure categories | `FailureCategory` enum; development-only register examples | Register validation tests | Final cases blocked by DEC-08 |
| Sections 5 and 6 | Development, pilot and held-out separation | `DatasetGroup` and scenario-register schema | Register validation tests | Development structure implemented; pilot/held-out records deferred |
| Section 5 | B0/B1/B2/P and two ablations | Comparison names appear only in proposal/planning scope | No implementation or experiment run | Deferred to Day 6 work |
| Section 6 | Metrics, runtime, API use and uncertainty | Reporting contract only | No experimental evidence | Deferred to Day 6–7 work |
| Section 7 | Synthetic data and controlled local source changes | Project `AGENTS.md`; baseline manifest; fault-isolation policy | Manifest and policy review | Approved boundary; source faults blocked by DEC-08 |

## Change control

When a value is frozen, add a dated entry containing the changed field, prior value, new value, decision source, reason, affected scenario IDs, affected framework/application commit IDs, and whether pilot or held-out evidence is affected. A frozen held-out setting must not change silently.

| Entry ID | Date | Changed field | Prior value | New value | Decision source | Reason | Affected scenarios | Affected commits | Held-out affected |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 2026-11-27-DEC-04 | 27 November 2026 | DEC-04 AI model identifier | `gpt-6.1-terra` (recorded 16 November 2026) | `gpt-5.6-luna` | Local `config/ai.properties` confirmed by pilot-freeze-record.md, 27 November 2026 | The local AI configuration in use at pilot freeze time records `gpt-5.6-luna`. The original DEC-04 entry recorded `gpt-6.1-terra`. Decision register corrected to match the actual operational model. | All pilot candidates | Pre-pilot (no held-out runs yet) | No |
