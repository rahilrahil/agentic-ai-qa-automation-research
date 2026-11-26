# Source Control and Fault Isolation Policy

## Current state

The research framework is version controlled in the root Git repository. The downloaded application installations are deliberately excluded from that repository because they contain third-party dependencies, generated files and local runtime data.

OrangeHRM 5.9 and OWASP Juice Shop 20.3.0 now each have a separate local Git repository. Their complete-source baseline commits and annotated tags are recorded in the application baseline manifest. S08 approved the four controlled failure categories, so source faults may be created only through the recorded scenario-specific patch or service-fault boundary.

## Required control before any source fault

Before editing either application source:

1. Start from the recorded dedicated local repository and tagged untouched baseline, or use a clean upstream checkout with the same recorded version.
2. Create one branch or one patch set for exactly one controlled fault and name it with its scenario ID.
3. Record the framework commit ID, application baseline ID, fault branch/patch ID, configuration version and scenario ID for every run.
4. Keep fault metadata, expected failure label and oracle result outside the evidence delivered to the diagnosis agent.
5. Restore and verify the clean baseline before activating a different fault.

## Isolation rules

- A primary-scoring scenario may activate only one intended fault.
- A locator change in application source is locator drift only when the intended control and behaviour remain correct.
- A product-behaviour defect in application source is a genuine regression only when the expected application outcome is violated.
- An invalid locator in automation code is an automation defect, not an injected application regression.
- Environment failures must not modify application behaviour.
- If more than one cause is active or evidence is unclear, record the case as mixed/unclear and exclude it from primary scoring.

## Restore verification

For baseline smoke work, `restore-research-app-baselines.ps1` verifies the selected repositories are clean at their annotated baseline tags before the run. After the run, it restores those tags, removes Juice Shop's run-created `logs` and `data` files, and verifies a clean working tree. The baseline smoke script calls both modes automatically unless it is explicitly asked to keep servers running.

Fault-specific restore verification must verify the recorded baseline identifier, successful application readiness, scenario preconditions and absence of the prior fault before the next run. A restore that cannot be verified makes the next scenario incomplete rather than valid. The Juice Shop locator variant has an executable apply/reset script at `scripts/faults/invoke-juice-shop-locator-fault.ps1`; the diagnosis evidence never receives its patch identifier or oracle result.
