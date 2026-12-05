# Application recovery callback evidence

Date: 4 December 2026 (Asia/Karachi)

Implemented callbacks:

- Juice Shop locator recovery (`PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001`).
- Juice Shop timing recovery (`PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001`).
- OrangeHRM employee-list locator recovery (`PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001`).
- OrangeHRM login-readiness timing recovery (`PILOT-ORANGEHRM-TIMING-LOGIN-001`).

`ApplicationRecoveryActionFactory` registers all four callbacks in one `RecoveryActionRegistry`. Each callback validates its exact approved scenario target and recovery type; unsupported targets/types fail closed.

## Execution evidence

The opt-in `ApplicationRecoveryCallbacksIT` was executed with the development-only candidate-threshold mode enabled (`60%`, `development` dataset) and the local application services available:

- OrangeHRM baseline employee-list locator failed against the injected source change; the approved alternate locator callback recovered the employee-list check.
- OrangeHRM timing callback verified the login page readiness boundary.
- Juice Shop timing callback verified the ready search application boundary.
- Juice Shop locator callback: recovery executed, the approved search assertion passed, and the same-session baseline reset passed.
- Juice Shop timing callback: bounded readiness recovery executed.
- OrangeHRM locator callback: registered recovery path executed against the controlled employee-list boundary.
- OrangeHRM timing callback: bounded login-readiness recovery executed.
- Maven result: 4 tests passed, 0 failures, 0 errors.

The shared fault-start script was also corrected to rebuild Juice Shop's frontend bundle before restarting the server. This is required because a source-level locator change is otherwise absent from the browser's compiled bundle.

The OrangeHRM source was then restored to `orangehrm-employee-list`, rebuilt, and the local servers were restarted. The fault-specific integration test is opt-in so a clean baseline suite cannot silently depend on an active fault.

This evidence verifies the four registered callback paths and their candidate-mode execution boundaries only. It does not claim that the full pilot matrix or all five repeats have been executed.
