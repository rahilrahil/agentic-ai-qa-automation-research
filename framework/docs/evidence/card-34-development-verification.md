# Card 34 — Development verification evidence

## Scope

The development register is limited to the approved two applications and four scored failure categories. It contains one controlled development case for every committed fault variant (10 cases total): OrangeHRM has locator drift, timing, service failure and two genuine-regression cases; Juice Shop has locator drift, timing, service failure and two genuine-regression cases. No pilot or held-out case is included.

## Safety and isolation checks

- The fault catalogue validator requires both applications to cover locator drift, timing, environment failure and genuine regression.
- Every catalogue entry keeps `groundTruthHidden=true`.
- The reversible fault runner always executes reset in a `finally` block, including when the scenario action fails.
- The repeat store rejects duplicate repeat records and preserves each of the five repeat results independently.
- The evidence boundary tests enforce the approved evidence fields and the maximum two diagnostic checks.
- The application source patches are checked with `git apply --check`; no patch is activated by the verification command.

## Verification command

From the framework directory:

```powershell
.\scripts\verify-development-cases.ps1
```

The command reports `PATCH_OK` for all eight source patches, validates the three environment-control scripts, runs `mvn test`, and finishes with `DEVELOPMENT_CASE_VERIFICATION_PASSED`. It does not start/stop applications, modify source, modify the database, or run pilot/held-out cases.

## Result

The committed development-case register, fault catalogue, reversible execution boundary, safety tests and framework tests passed. This is development verification only; it is not a claim that pilot or held-out research measurements have been collected.
