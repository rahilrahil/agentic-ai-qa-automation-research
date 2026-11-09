---
name: agentic-qa-research
description: Implement, extend, review, or verify the OrangeHRM and OWASP Juice Shop agentic-AI QA research framework while preserving its shared architecture, reusable automation methods, research isolation, and test controls.
---

# Agentic QA Research

Use this skill for work inside the `research-apps` project that changes or evaluates the Java automation framework, scenario register, controlled application variants, evidence pipeline, diagnosis agent, safety policy, recovery, oracle, experiments or research reporting.

Read the project-root `AGENTS.md` before acting. If work enters an application directory, also read its nearest `AGENTS.md` and follow the more specific repository conventions.

## Establish the task boundary

Identify the Trello card, user-approved requirement or research question in scope. Inspect existing code, configuration, tests and status documentation before changing files. Do not broaden a foundation task into fault injection, AI diagnosis, recovery or experimentation without authorization for that scope.

When a research parameter is unresolved, implement only the parts that remain valid regardless of the eventual decision, such as interfaces, schemas or validation. Document the deferred decision rather than inventing a value.

## Preserve the shared design

- Route application-neutral behavior through shared core/common services.
- Route OrangeHRM and Juice Shop behavior through their adapters and small Page Object/component classes.
- Keep locators out of Cucumber steps and orchestration code.
- Keep the outcome oracle independent from the diagnosis and recovery path.
- Keep evidence given to the agent free of injected-fault metadata and research ground truth.

## Build reusable behavior

Before implementing behavior, search for an existing equivalent. When behavior repeats across scenarios or applications, extract it at the narrowest correct boundary:

- Shared browser/wait/configuration/artifact behavior belongs in core services.
- User-intent workflows belong in application adapters or workflow classes.
- Repeated interaction with a page region belongs in a granular component object.
- Repeated BDD setup and cleanup belongs in hooks, not individual steps.

Reusable methods must be cohesive, parameterized, typed and independently testable. Prefer domain names such as `openBaseline`, `visibleProductCount` or `captureScreenshot` over vague names such as `handle`, `process` or `commonUtility`. Avoid hidden mutable state and duplicated wait or cleanup logic.

Do not force a reusable abstraction around a one-off statement unless it represents a stable concept. The goal is auditable reuse, not a larger collection of generic helpers.

## Implement clearly

Use configuration for URLs, timeouts, browser options, paths and other values expected to vary. Keep secrets in environment variables only.

Add comments or JavaDoc where they preserve research intent, explain a safety boundary, or clarify lifecycle ownership. Do not add comments that merely restate the code. Keep methods small enough that ordinary control flow is clear from names and structure.

For a controlled application-source fault, preserve the baseline, make the variant minimal and reversible, and record the exact changed element or behavior. An invalid locator added only to automation code is a test defect, not an application regression.

## Verify proportionately

From the `research-apps` root, use the maintained scripts:

```powershell
& .\framework\scripts\test-foundation.ps1
& .\framework\scripts\test-ui-smoke.ps1
& .\framework\scripts\build.ps1
```

Run foundation tests for shared logic. Run UI smoke tests for browser, configuration, Page Object, component, adapter or application-readiness changes. Add focused unit, BDD or integration coverage for new reusable methods.

Before completion, apply the documentation-maintenance rules in the project-root `AGENTS.md`. Update only documentation affected by the task; when none is affected, report `Documentation impact: none`.

Confirm that:

- failed Cucumber scenarios fail the Maven build;
- WebDriver state is isolated and cleaned up;
- locally started services are stopped after testing unless explicitly retained;
- no secret, ground truth or oracle result leaks into agent evidence;
- implemented and deferred scope is accurately documented.

Finish by reporting the implementation, verification results and any intentionally deferred research decisions without claiming unexecuted experiments.
