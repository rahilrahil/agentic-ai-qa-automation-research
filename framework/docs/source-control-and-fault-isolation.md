# Source Control and Fault Isolation Policy

## Current state

The research framework is version controlled in the root Git repository. The downloaded application installations are deliberately excluded from that repository because they contain third-party dependencies, generated files and local runtime data.

OrangeHRM 5.9 and OWASP Juice Shop 20.3.0 are not currently separate local Git repositories. Therefore, the required baseline tags, fault branches and per-run application commit IDs do not yet exist. This is an explicit gap, not an assumed control.

## Required control before any source fault

After S08 is approved and before editing either application source:

1. Create a dedicated local repository for the selected application source or use a clean upstream checkout.
2. Commit and tag the untouched baseline with the application version and archive SHA-256 recorded in the baseline manifest.
3. Create one branch or one patch set for exactly one controlled fault and name it with its scenario ID.
4. Record the framework commit ID, application baseline ID, fault branch/patch ID, configuration version and scenario ID for every run.
5. Keep fault metadata, expected failure label and oracle result outside the evidence delivered to the diagnosis agent.
6. Restore and verify the clean baseline before activating a different fault.

## Isolation rules

- A primary-scoring scenario may activate only one intended fault.
- A locator change in application source is locator drift only when the intended control and behaviour remain correct.
- A product-behaviour defect in application source is a genuine regression only when the expected application outcome is violated.
- An invalid locator in automation code is an automation defect, not an injected application regression.
- Environment failures must not modify application behaviour.
- If more than one cause is active or evidence is unclear, record the case as mixed/unclear and exclude it from primary scoring.

## Restore verification

The restore procedure must verify the recorded baseline identifier, successful application readiness, scenario preconditions and absence of the prior fault before the next run. A restore that cannot be verified makes the next scenario incomplete rather than valid.
