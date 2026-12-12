# Pilot-candidate scenario register

These records are separated from the development register and from held-out data. Each record maps one pilot-candidate scenario ID to one already approved fault-variant ID and its exact application flow. The feature files are kept under application/flow folders and are not included in the default smoke runner.

| Scenario ID | Application | Flow | Category | Approved fault variant |
| --- | --- | --- | --- | --- |
| PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001 | OrangeHRM | Employee list | LOCATOR_DRIFT | ORANGE-LOCATOR-EMPLOYEE-LIST-001 |
| PILOT-ORANGEHRM-TIMING-LOGIN-001 | OrangeHRM | Login readiness | TIMING | ORANGE-TIMING-LOGIN-001 |
| PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001 | OrangeHRM | Service health | ENVIRONMENT_FAILURE | ORANGE-ENVIRONMENT-SERVICE-001 |
| PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001 | OrangeHRM | Employee list | GENUINE_REGRESSION | ORANGE-REGRESSION-EMPLOYEE-LIST-001 |
| PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001 | OrangeHRM | Dashboard | GENUINE_REGRESSION | ORANGE-REGRESSION-DASHBOARD-001 |
| PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001 | Juice Shop | Apple search | LOCATOR_DRIFT | JUICE-LOCATOR-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001 | Juice Shop | Apple search | TIMING | JUICE-TIMING-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001 | Juice Shop | Service health | ENVIRONMENT_FAILURE | JUICE-ENVIRONMENT-SERVICE-001 |
| PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001 | Juice Shop | Apple search | GENUINE_REGRESSION | JUICE-REGRESSION-SEARCH-APPLE-001 |
| PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001 | Juice Shop | Banana search | GENUINE_REGRESSION | JUICE-REGRESSION-SEARCH-BANANA-001 |

All 10 records are retained for the pilot by the researcher decision on 27 November 2026: all five OrangeHRM candidates and all five Juice Shop candidates. They remain pilot candidates, not held-out data. Scenario membership, repeat count and analysis settings must still be frozen in the documented pre-held-out freeze step.

## Juice Shop locator-to-timing reset invariant — 12 December 2026

When `JUICE-LOCATOR-SEARCH-APPLE-001` is reset, restoring the source template
alone is insufficient because the browser uses the compiled frontend bundle.
The reset must rebuild the clean frontend bundle before starting the baseline
service or running a later scenario. `PilotCandidateSteps.reset()` and
`start-research-apps.ps1 -RebuildJuiceShopFrontend` now enforce this sequence.
The adjacent locator-then-timing B1 lifecycle check passed; the historical 60
timing matrix entries remain invalid for timing analysis pending corrected
matrix execution.
