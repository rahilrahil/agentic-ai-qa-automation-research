# Live diagnosis and oracle wiring evidence

Date: 28 November 2026 (Asia/Karachi)

## AI diagnosis

`DiagnosisExecutionService` now connects a persisted run directory to `EvidencePackageFactory` and then to `BoundedFailureDiagnosisAgent`; no hidden fault metadata or oracle result is added to the request.

The opt-in `LiveDiagnosisExecutionIT` was executed with the local `config/ai.properties` and the configured OpenAI client:

- API call completed within the configured 20-second diagnosis boundary.
- The response was parsed into the strict diagnosis contract (`abstained=false`).
- Usage ledger recorded one attempt, response and reasoning token counts, and outcome `diagnosed` without storing the key or prompt.
- The first live call abstained because the model returned prose; the prompt was tightened to the allowed category enum and the parser was made safe for fenced/embedded JSON. The subsequent live call produced a structured diagnosis.

The final diagnosis category and confidence are emitted only in the local test output; secrets and model response content are not committed.

## Independent oracles

`WebDriverIndependentOracleFactory` now registers concrete checks for all ten frozen pilot IDs:

- Juice Shop Apple/Banana product-result checks.
- OrangeHRM employee-list and dashboard postcondition checks.
- OrangeHRM and Juice Shop HTTP service-health checks.

`IndependentOracleExecutionIT` executed the Juice Shop product-result and service-health checks against the running local application. Both returned `PASS` and Maven exited `0`.

## Pilot pipeline wiring

`LivePilotExecutionService` now connects explicit per-slot phase callbacks to `PilotExecutionCoordinator` and `PilotCasePipeline`, preserving five-repeat execution and reset-failure handling. It deliberately does not invent application steps: callers must supply the approved activation, scenario, diagnosis, safety, recovery, oracle, reset and reset-verification callbacks.

## Remaining boundary

These changes prove live diagnosis and concrete oracle wiring, but they do not claim that all ten pilot candidates have been run five times. Full pilot execution still requires running each frozen application workflow and fault/reset variant through the supplied phase callbacks, then collecting the pilot measurements needed to freeze the confidence threshold.
