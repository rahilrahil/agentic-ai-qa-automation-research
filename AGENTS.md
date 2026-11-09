# Agentic AI QA Research Project Rules

These instructions apply to the complete `research-apps` workspace. More specific instruction files inside an application remain applicable to work in that directory. Explicit user instructions take precedence.

## Approved foundation

- Use Java 21, Maven, Selenium 4, JUnit 5 and Cucumber BDD for the automation framework.
- Keep OrangeHRM Open Source and OWASP Juice Shop behind the shared application-adapter boundary.
- Treat `framework/src/main/resources/framework.properties` as the default source for URLs, browser behavior, timeouts and output paths. Permit controlled environment or system-property overrides.
- Never store API keys, passwords or other secrets in source, feature files, logs or effective configuration output.

## Architecture

- Implement shared browser, configuration, scenario, evidence and reporting behavior once in the framework.
- Keep application-specific pages, components and workflows in their own application packages.
- Use granular Page Objects. Split navigation, grids, dialogs and other independently reusable regions into component objects instead of growing large page classes.
- Keep raw Selenium locators private to Page Objects or component objects. Cucumber steps and research orchestration must call intent-level methods.
- Keep assertions and independent research oracles outside Page Objects.
- Preserve explicit boundaries between evidence collection, diagnosis, safety decisions, recovery, independent verification and reporting.

## Reusable methods

- Search for an existing method or component before adding another implementation.
- Extract behavior that is used more than once, or is expected across multiple scenarios, into a named reusable method.
- Put cross-application behavior in shared core/common services. Put application-specific behavior in its adapter, workflow, page or component.
- Centralize browser creation, waits, screenshots, configuration loading, scenario cleanup and result-path handling. Do not reproduce these operations in step definitions.
- Reusable methods must have one clear responsibility, meaningful names, typed inputs/outputs and no hidden dependency on execution order.
- Pass variable data as parameters. Do not hard-code URLs, credentials, timeouts, scenario identifiers or application-specific values inside shared methods.
- Do not create a generic dumping-ground utility class. Reuse must follow a clear domain boundary.
- Do not abstract a genuinely one-off operation unless the abstraction creates a stable domain concept; premature abstraction makes research behavior harder to audit.
- Add or update focused tests whenever shared reusable behavior changes.

## Code clarity and comments

- Add meaningful comments or JavaDoc for research safeguards, non-obvious decisions, lifecycle ownership and important assumptions.
- Comments must explain why a rule exists or what invariant it protects. Do not narrate obvious syntax.
- Prefer small methods and descriptive names over explanatory comment blocks.
- Remove temporary debug output, dead code and placeholder logic before declaring work complete.

## Research integrity

- Do not expose injected fault type, ground truth, oracle result or expected diagnosis to the diagnosis agent.
- Keep development, pilot and held-out scenario data explicitly separated.
- Treat injected application-source changes as controlled, reversible variants. Preserve an unchanged baseline and record the exact variant used.
- Do not silently decide unresolved experimental parameters. Record the missing decision and limit implementation to approved foundations or contracts.
- Do not fabricate experimental runs, measurements or conclusions.

## Documentation maintenance

At the end of every implementation or update, evaluate its documentation impact. Update only the files affected by the change; do not create documentation churn in unrelated files.

- Update `framework/docs/architecture.md` when module boundaries, dependency direction, adapter responsibilities or another architectural decision changes.
- Update `framework/docs/implementation-status.md` when a card or requirement becomes implemented, partially implemented, blocked, superseded or intentionally deferred.
- Update `framework/README.md` when setup, commands, supported overrides, configuration or user-facing framework operation changes.
- Update `framework/src/main/resources/framework.properties` and its configuration documentation together when configurable behavior or a configurable value is added, renamed or removed.
- Update the relevant scenario register when a scenario definition, status, evidence availability, reset rule or dataset allocation changes.
- Update related comments and JavaDoc when the behavior, assumption, lifecycle or safety invariant they explain changes.
- Update this `AGENTS.md` only for durable project-wide rules. Update the project `SKILL.md` only when the reusable implementation, review or verification workflow changes.
- If no documentation is affected, state `Documentation impact: none` in the completion report instead of editing unrelated files.

## Verification

- Compile with the repository-provided Java 21 and Maven scripts.
- Run `framework/scripts/test-foundation.ps1` for non-UI framework changes.
- Run `framework/scripts/test-ui-smoke.ps1` when browser, Page Object, adapter, configuration or application readiness behavior changes.
- A failed Cucumber scenario must produce a failed Maven result; never accept a false-green build.
- Ensure WebDriver instances and locally started application processes are closed after verification unless the user explicitly asks to keep them running.
- Report what was implemented, what was verified and what remains intentionally deferred.

## Application-source changes

- Before changing OrangeHRM or Juice Shop source, inspect that application's own conventions and nested `AGENTS.md`, when present.
- Keep controlled fault variants minimal and traceable; do not combine unrelated UI or behavior changes in one variant.
- Never treat a change made only in automation code as a genuine application regression.

## Project skill

For implementation, extension, review or verification of this research framework, use `.ai/skills/agentic-qa-research/SKILL.md`.
