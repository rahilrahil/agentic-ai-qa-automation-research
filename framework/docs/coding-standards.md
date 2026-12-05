# Framework coding standards

This framework uses focused classes and intent-based methods so the research
rules remain reviewable.

- Comments explain a safety rule, research decision, boundary, or non-obvious
  implementation choice; they do not repeat the code.
- Public contracts and complex reusable methods use JavaDoc.
- Browser mechanics, evidence writing, parsing, reset, and verification are
  shared through focused services. Step definitions and page objects do not
  duplicate low-level WebDriver calls.
- Evidence and result objects are immutable where practical. Missing evidence
  remains explicit and never becomes a successful result.
- Safety-critical branches document their hard-stop or abstention reason.
- Secrets, personal data, hidden fault labels, and oracle outcomes are never
  placed in comments, agent evidence, or diagnostic output.

The standards are applied together with the proposal traceability and evidence
boundary documented in `docs/architecture.md` and `docs/research-decision-register.md`.
