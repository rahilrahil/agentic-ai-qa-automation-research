# I07 — Juice Shop locator-fault verification

## Controlled artifact

- Application: OWASP Juice Shop 20.3.0
- Scenario: `JUICE-LOCATOR-SEARCH-APPLE-001`
- Source file: `applications/juice-shop-20.3.0/frontend/src/app/mat-search-bar/mat-search-bar.component.html`
- Fault: change the source button accessible name from `Open search` to `Open product search`.
- Automation locator left unchanged: `#searchQuery button[aria-label='Open search']`.
- Patch artifact: `applications/juice-shop-20.3.0/faults/JUICE-LOCATOR-SEARCH-APPLE-001.patch`
- Operator boundary: `framework/scripts/faults/invoke-juice-shop-locator-fault.ps1`

## Verification record

1. The source patch applied cleanly to the complete Juice Shop baseline.
2. Activation verification found `aria-label="Open product search"` in the source.
3. A production frontend build succeeded while the fault was active; the generated bundle contained `Open product search` and did not contain the baseline `Open search` label.
4. The reset script reversed the patch and restored the source file byte-for-byte from the complete baseline.
5. A second production frontend build succeeded after reset; the generated bundle contained `Open search` and did not contain `Open product search`.
6. The application repository returned to a clean working tree after reset.

The generated `frontend/dist` output was used only as build verification and was not edited manually or used as the fault source. Fault metadata, ground truth and oracle results remain outside diagnosis-agent evidence.

## Additional source variants verified

- `JUICE-TIMING-SEARCH-APPLE-001`
- `JUICE-REGRESSION-SEARCH-APPLE-001`
- `JUICE-REGRESSION-SEARCH-BANANA-001`
- `ORANGE-REGRESSION-EMPLOYEE-LIST-001`
- `ORANGE-REGRESSION-DASHBOARD-001`
- `ORANGE-LOCATOR-EMPLOYEE-LIST-001`

The shared `invoke-controlled-source-fault.ps1` script applied and reset these artifacts successfully, including `ORANGE-LOCATOR-EMPLOYEE-LIST-001` against the tracked OrangeHRM employee page source. The OrangeHRM patch changes only the table class; the framework continues to target the baseline class, so the authenticated employee-list flow exposes the controlled locator drift. Compiled assets were not used as fault artifacts.
