# Pilot Freeze Record

**Freeze date:** 27 November 2026  
**Record status:** Pilot membership frozen; final confidence threshold remains intentionally unfrozen until pilot measurements.

## Frozen pilot membership

All ten approved pilot candidates are included. They remain separate from the held-out dataset.

| Scenario ID | Application | Failure category | Approved fault variant |
| --- | --- | --- | --- |
| PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001 | OrangeHRM Open Source 5.9 | LOCATOR_DRIFT | ORANGE-LOCATOR-EMPLOYEE-LIST-001 |
| PILOT-ORANGEHRM-TIMING-LOGIN-001 | OrangeHRM Open Source 5.9 | TIMING | ORANGE-TIMING-LOGIN-001 |
| PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001 | OrangeHRM Open Source 5.9 | ENVIRONMENT_FAILURE | ORANGE-ENVIRONMENT-SERVICE-001 |
| PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001 | OrangeHRM Open Source 5.9 | GENUINE_REGRESSION | ORANGE-REGRESSION-EMPLOYEE-LIST-001 |
| PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001 | OrangeHRM Open Source 5.9 | GENUINE_REGRESSION | ORANGE-REGRESSION-DASHBOARD-001 |
| PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001 | OWASP Juice Shop 20.3.0 | LOCATOR_DRIFT | JUICE-LOCATOR-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001 | OWASP Juice Shop 20.3.0 | TIMING | JUICE-TIMING-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001 | OWASP Juice Shop 20.3.0 | ENVIRONMENT_FAILURE | JUICE-ENVIRONMENT-SERVICE-001 |
| PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001 | OWASP Juice Shop 20.3.0 | GENUINE_REGRESSION | JUICE-REGRESSION-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001 | OWASP Juice Shop 20.3.0 | GENUINE_REGRESSION | JUICE-REGRESSION-SEARCH-BANANA-001 |

Distribution: each application has one locator, one timing, one environment and two genuine-regression candidates.

## Frozen execution rules

- Each retained scenario is planned for five independent repeats; each repeat must have a separate result record.
- Development, pilot and held-out datasets remain separate.
- The injected fault, ground truth and independent oracle result remain hidden from the diagnosis agent.
- Evidence is restricted to the proposal-approved evidence sources and the maximum two additional diagnostic checks.
- A reset or reset verification failure is recorded as `INCOMPLETE`; it is not silently replaced.
- Recovery remains disabled unless the frozen threshold, Low-risk gate and all safety conditions permit it.
- The final confidence threshold is not selected in this record. Candidate thresholds 60%, 70%, 80% and 90% will be evaluated from pilot measurements and frozen before held-out testing.

## Version and baseline record

| Item | Recorded value |
| --- | --- |
| OrangeHRM application baseline | `415e9d3715c6e76ae4b5bb399297a1095926f4c0` |
| Juice Shop application baseline | `c3fce8524817fb9135bde213476e410b5e358a09` |
| Framework baseline | `bd366db0f342a8437eadad92915e59e534c8ca61` |
| Browser | Chrome, recorded environment manifest |
| WebDriver resolution | WebDriverManager only |
| AI provider | OpenAI |
| AI model | `gpt-5.6-luna` (current local AI configuration) |
| Reasoning effort | `medium` |
| Diagnosis deadline | 20 seconds |
| Technical API retries | 1 |
| API key | Local ignored configuration only; not recorded here |

This record freezes pilot membership and execution rules. It does not claim that fault activation, recovery callbacks, independent oracles or pilot runs have already been executed.
