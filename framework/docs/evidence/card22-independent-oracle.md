# Card 22 — independent oracle audit

Date: 4 December 2026 (Asia/Karachi)

## Audit result

`WebDriverIndependentOracleFactory` has explicit fixed checks for all ten frozen
pilot scenario IDs. The checks do not call the diagnosis agent, read hidden fault
identifiers, or use the agent's diagnosis as an expected result:

- OrangeHRM employee-list: URL boundary plus independent table-row count.
- OrangeHRM dashboard: independent dashboard-root presence.
- OrangeHRM login/timing: independent employee-list postcondition after the flow.
- Juice Shop Apple/Banana search: independent visible product-result check.
- Both service-failure scenarios: independent HTTP health response.

Each result is stored in `PilotExecutionRecord.oracle` as `PASS`, `FAIL`, or
`UNKNOWN` with its evidence text.

## UNKNOWN audit

The existing historical corpus contains three `UNKNOWN` oracle records. All three
have the same recorded cause: `NoSuchSessionException` from a browser session that
had already closed before the oracle step. Historical records were not edited.
The current hook order keeps pilot cleanup/reset before browser teardown, and the
fresh baseline oracle integration execution completed with **2/2 tests passed,
0 failures, 0 errors**. Fresh pilot records therefore preserve the oracle outcome
and evidence instead of converting a missing session into `PASS`.

The immutable audit command `scripts/audit-oracle-unknowns.ps1` classifies every
historical `UNKNOWN` record and writes
`artifacts/results/oracle-unknown-resolution.json`. Its validation passed after
scanning 131 full records: 3 classified historical session-closure cases and 0
unclassified cases. It does not rewrite any record.

This evidence does not claim that historical `UNKNOWN` records were retroactively
repaired; they remain an auditable baseline.

## Denominator and coverage reporting

`OracleMeasurementReport` and `scripts/audit-oracle-measurements.ps1` now provide a
separate, reproducible report for executed pilot records. Only JSON files with
`schemaVersion=pilot-execution-v1` are included; matrix plans and unrelated JSON
files are excluded. The report includes the overall denominator, oracle-executed
count, PASS/FAIL/UNKNOWN/NOT_EXECUTED counts, and the same fields per scenario.
It does not convert `UNKNOWN` or `NOT_EXECUTED` into a result.

Verification:

```text
mvn -q -Dtest=OracleMeasurementReportTest,IndependentOracleExecutionIT test
PASS (0 failures, 0 errors)

scripts/audit-oracle-measurements.ps1 -RecordsDirectory artifacts/results/full-pilot/full
denominator=50, oracleExecuted=40, PASS=28, FAIL=11, UNKNOWN=1, NOT_EXECUTED=10
```

The generated report is `artifacts/results/oracle-measurement-audit-2026-12-04.json`.
The 50-record corpus therefore has explicit oracle coverage and denominators, but
it is not claimed to be a complete fresh comparison matrix: ten records did not
reach the oracle and one outcome is `UNKNOWN`.

## Fresh lifecycle verification

The historical persistence mismatch was not repaired by editing old records. New
isolated executions verified the current lifecycle:

- OrangeHRM environment-service repeat 1: 6/6 steps passed, oracle `PASS`,
  `oracle.executed=true`, reset verified.
- Juice Shop Apple-regression repeat 1: 6/6 steps passed, oracle `PASS`,
  `oracle.executed=true`, reset verified.

Each fresh directory reported denominator `1`, oracle executed `1`, PASS `1`,
UNKNOWN `0` and NOT_EXECUTED `0`. The earlier Juice Shop
`NoSuchSessionException` was not reproduced; its historical record remains
unchanged and auditable.
