# Revised comparison-matrix plan

The official comparison execution target is now **360 independent records**.

`5 conditions × 4 threshold candidates × 6 scenarios × 3 repetitions = 360 records`

The five conditions and four threshold candidates remain unchanged. The same six
scenarios must be used across every condition and threshold, with three independent
repetitions per scenario.

The revised six-scenario set is frozen for this comparison run:

- OrangeHRM: locator drift, login-readiness timing, employee-list regression.
- Juice Shop: locator drift, service/environment failure, Apple-search regression.

Together these cover both applications and all four fault categories. The same six
IDs are used across every condition and threshold; no additional scenario is added
to the revised matrix.

The earlier 1,000-record execution target (`5 × 4 × 10 × 5`) is superseded and
must not be mixed with the revised 360-record dataset. Existing records from the
earlier run remain historical evidence only.
