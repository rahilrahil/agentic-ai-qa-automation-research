# I07 evidence: Juice Shop locator recovery

Date: 28 November 2026 (Asia/Karachi)

## Controlled fault activation

- Fault: `JUICE-LOCATOR-SEARCH-APPLE-001`
- Scenario: `PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001`
- Source artifact: Juice Shop search-button accessible name changed from `Open search` to `Open product search`.
- The source patch was activated with `framework/scripts/faults/invoke-juice-shop-locator-fault.ps1 -Mode Activate`.
- The frontend was rebuilt from the patched source. Verification found `Open product search` in `frontend/dist/frontend/main.js` and no `Open search` string.

## Failure execution

The targeted `JuiceShopCheckoutIT` was executed against the restarted local Juice Shop server. It failed at the unchanged baseline locator:

`#searchQuery button[aria-label='Open search']`

The failure was a Selenium `TimeoutException` at `ProductSearchComponent.searchFor`, with Maven exit code `1`. This confirms the source fault was active in the served application and was not a synthetic assertion.

## Recovery execution

`JuiceShopLocatorRecoveryIT` then executed the same local application. It verified:

1. The baseline locator failed.
2. The registered `RecoveryActionRegistry` callback for the exact pilot scenario was invoked with one `LOCATOR` action and target `Apple`.
3. The callback used only the approved alternate locator `#searchQuery button[aria-label='Open product search']`.
4. The search recovered and `Apple Juice (1000ml)` was visible.

Maven result: `Tests run: 1, Failures: 0, Errors: 0`.

## Reset and clean-baseline verification

- `invoke-juice-shop-locator-fault.ps1 -Mode Reset` restored the source patch.
- The baseline frontend was rebuilt; `Open search` was present and `Open product search` was absent in the generated bundle.
- Both local servers were restarted.
- The normal `JuiceShopCheckoutIT` then passed: `1` scenario, `8` steps, Maven exit code `0`.

This evidence proves the Juice Shop locator-fault callback and its clean reset for this candidate. It does not claim that the complete AI diagnosis, recovery policy, oracle registry, or full multi-case pilot is complete.
