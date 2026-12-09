# RnD: Related Work — Public Implementations & Framework Applicability

*Prepared: 2026-12-05 | Based on KJCIS_Research_Proposal_Updated_Revised and internet research*

---

## Public code availability summary

| Paper | Public Code | Link |
|---|---|---|
| Healenium (n.d.) | ✅ Apache 2.0 | https://github.com/healenium/healenium-web |
| Similo — Nass et al. 2023 | ✅ Replication pkg (Java) | https://github.com/michelnass/Similo2 |
| Similo — Kluge wrapper | ✅ MIT (Selenium 4 Java) | https://github.com/ast-fortiss-tum/web-element-localization-using-similo-like-approaches |
| Malhotra 2026 (JSS) | ✅ MIT (TypeScript) | https://github.com/SuneetMalhotra/agent-harness |
| Malhotra dataset | ✅ Public | https://huggingface.co/datasets/SuneetM/false-heal-benchmark |
| Xu et al. 2023 / ICST 2025 | Dataset released | arXiv:2312.05778 |
| TRACE — Tu et al. 2025 | ❌ Not found | — |
| VISTA — Stocco et al. 2018 | ❌ Not found | — |
| Brisset et al. 2022 | ❌ Not found | — |
| Semter — Qi et al. 2023 | ❌ Not found | — |
| De-flake — Ziftci 2020 | ❌ Google-internal | — |
| Parry et al. 2023 / 2025 | ❌ Not found | — |

---

## A. Healenium

### What it does

Healenium wraps a Selenium `WebDriver` as a Java proxy (`SelfHealingDriver.create(delegate)`). On
`NoSuchElementException`, it runs the **LSC algorithm** (Longest Common Subsequence on DOM node
paths) comparing the current page's DOM against the stored baseline locator path from the last
passing run. It produces ranked candidate locators, picks the one with the highest score above
`score-cap` (default 0.6), and reports the healed locator. Baselines are stored in a PostgreSQL
backend via a Docker service.

### Architecture (confirmed from source)

```
SelfHealingDriver (Java proxy)
  → SelfHealingEngine.java (orchestrates healing)
    → healenium-backend (Docker + Postgres, stores node paths)
    → treecomparing module (LSC scoring — not publicly browsable as of 2026-12-05)
  → score-cap threshold (0.6 default)
  → recovery-tries (how many candidates to try)
  → returns healed XPath or CSS selector
```

### Default configuration (from README)

```properties
recovery-tries = 1
score-cap = 0.6
heal-enabled = true
hlm.server.url = http://localhost:7878
```

### Relevance to this framework

- The `score-cap` pattern maps directly to `pilot.thresholdCandidate`: Healenium gates healing on
  a minimum similarity score; this framework gates recovery on minimum confidence.
- Healenium's pass-then-compare storage is the runtime analogue of what the risk rubric does
  statically from evidence.
- **Critical finding from Malhotra 2026**: Healenium recovered only 23% (12/53 adversarial
  perturbations) with a **false-heal rate of 0.77** because the broken utility-class selector still
  matched a sibling — Healenium healed to the wrong element. This is precisely the false-healing
  problem the risk gate is designed to prevent. It makes a strong empirical case for the gated
  approach.
- The `@DisableHealing` annotation concept could inform a `@HardStop` annotation for specific
  Selenium actions in the framework's test code.

---

## B. Similo (Nass et al. 2023) — Complete scoring formula

### GitHub

- Replication package: https://github.com/michelnass/Similo2 (Java, requires Java 8+)
- Third-party Selenium 4 wrapper: https://github.com/ast-fortiss-tum/web-element-localization-using-similo-like-approaches
  (MIT license, Java, MySQL storage, drop-in `driver.findElement(Similocator.similo(By.id("x")))`)

### Full scoring formula (verified from WidgetLocator.java source)

**Score = Σ(similarity_i × weight_i)** summed over attributes present on both target and candidate.

| Attribute | Weight | Comparison method |
|---|---|---|
| `tag` | **1.5** | Exact match: 1 if equal (case-insensitive), else 0 |
| `name` | **1.5** | Exact match |
| `id` | **1.5** | Exact match |
| `visible_text` | **1.5** | Levenshtein string similarity: `(len − dist) / len` on alphanumeric-stripped strings |
| `neighbor_text` | **1.5** | Word overlap within 50 px: `min(existsCount × 100 / wordCount, 100) / 100` |
| `class` | 0.5 | Levenshtein string similarity |
| `href` | 0.5 | Levenshtein |
| `alt` | 0.5 | Levenshtein |
| `xpath` | 0.5 | Levenshtein |
| `idxpath` | 0.5 | Levenshtein |
| `is_button` | 0.5 | Exact match |
| `location` | 0.5 | Pixel distance: `max(100 − pixelDist, 0) / 100` |
| `area` | 0.5 | Integer similarity: `(max − |a−b|) × 100 / max / 100` |
| `shape` | 0.5 | Integer similarity |

Additional rules from source:
- Candidate filtered out if width or height ≤ 0.
- `visible_text` kept only if 3–50 chars, no newline or tab.
- Candidates with a max-possible score below the current best are pruned early.
- **No minimum threshold** — best candidate always returned; threshold choice is app-specific.

### Paper results

Reduced failure rate from 24% → 12% (halved) across 48 web applications.
Average localization time: 3 ms.

### Relevance to this framework

1. **Locator-replacement ranking**: After the LLM proposes a replacement locator, Similo can
   independently rank it among all matching DOM candidates. If the proposed locator scores highest
   and is clearly ahead of the second-best, that is evidence supporting Low target ambiguity (factor
   1 in the risk rubric = 0). If multiple candidates score similarly, it supports High ambiguity
   (factor 1 = 2).

2. **Automated ambiguity scoring**: Similo can directly populate the `target_ambiguity` risk factor:
   - Score gap (best − second) ≥ 1.0: one intent-matched target → ambiguity = 0
   - Score gap 0.3–1.0: one leading target with plausible alternative → ambiguity = 1
   - Score gap < 0.3: multiple similar targets → ambiguity = 2

3. **Drop-in Selenium wrapper**: The `similocator` library works with Selenium 4 and stores element
   info in MySQL. It could be used in the B1 (rules-only) condition to provide a Similo-based
   locator suggestion without LLM involvement.

---

## C. Malhotra 2026 — The closest related study

### GitHub and data

- Code: https://github.com/SuneetMalhotra/agent-harness (TypeScript, MIT, tag `v1.5.2-jss-inpractice`)
- Dataset: https://huggingface.co/datasets/SuneetM/false-heal-benchmark
- Zenodo: https://doi.org/10.5281/zenodo.20576685
- JSS article DOI: https://doi.org/10.1016/j.jss.2026.113157

### Benchmark

**Supabase Studio** (React admin UI, run locally via Supabase CLI 2.105.0):
- 65 perturbations across 5 difficulty bands (13 each):
  1. Class rename
  2. ID / test-ID rename
  3. DOM restructuring (wrap target in extra containers)
  4. Sibling re-text (change nearby sibling text to confuse text-based locators)
  5. Attribute stripping / minification

After scoring, 53 common perturbations (9 did not resolve on load).

**Grafana** (N=80 perturbations).

### Identity oracle

Marks the true target with a persistent invisible attribute before mutation. The resolver uses a
semantic query `{role, text, aria}`. Success = resolved element is the marked node. False-heal = a
different element was resolved. Miss = nothing resolved. The marker survives all five bands (the
attribute-stripping band is restricted from removing it).

### Key results (from paper.md, verified)

| Resolver | Recovery (N=53) | False-heal rate | Miss rate | Median time |
|---|---|---|---|---|
| Brittle-only (original broken) | 0% | 0.57 | 0.43 | — |
| Healenium 3.5.1 | 23% (12/53) | **0.77** | 0.00 | 315 ms |
| Text-role heuristic (no LLM) | 34% (18/53) | 0.57 | 0.09 | 2 ms |
| **LLM DOM-healer (Claude claude-sonnet-4-6)** | **62% (33/53)** | **0.26** | 0.11 | ~4.8 s |

**Generalization — Grafana (N=80)**:
- Claude claude-sonnet-4-6: 68% (54/80)
- Text-role heuristic: 20%

**Cross-layer coupling** (structural context from prior clean run): 60% → 68%, McNemar p~0.23 (not
significant, N=57).

**Confidence thresholds** used in the implementation:
- DOM healer: accept if confidence ≥ **0.70**
- Vision healer (fallback): accept if confidence ≥ **0.60**

### LLM prompt structure (from intelligence.ts)

```
System: "You are a DOM healer agent for a mobile testing framework.
Given the page source and a semantic description of an element,
emit ranked locator-strategy candidates with confidence scores.
Output JSON only."

User: "Semantic name: '{role} {text} {aria}'"

Response: { candidates: [{ strategy, confidence }] }
```

### Limitations the paper acknowledges

- Same model (Claude claude-sonnet-4-6) used for both healing and evaluation (contamination risk).
- Benchmark apps (TodoMVC, Supabase, Grafana) are likely in model pre-training data.
- Thresholds tuned on a development corpus; overlap with eval targets undocumented.
- **Recommendation**: treat LLM healing as "assisted triage, not autopilot"; gate behind human
  approval or confidence threshold; track false-heals separately from misses.

### What this means for the proposal

The **26% false-heal rate** from an ungated LLM DOM-healer on locator-only perturbations is the
key baseline. The proposal's B2 condition (ungated agent) is expected to match this ~26% false-heal
rate. The P condition (full gated agent) is designed to reduce it. The proposal extends Malhotra
by: (a) adding timing, environment, and regression failure categories; (b) adding a 4-factor risk
rubric; (c) comparing 5 conditions including two ablations; (d) using an independent oracle from a
Cucumber step rather than a programmatic attribute marker.

---

## D. ChatGPT Explanation-Consistency (Xu et al. 2023 / ICST 2025)

### Source

arXiv:2312.05778 — https://arxiv.org/abs/2312.05778. Dataset publicly released (URL not given in
paper).

### Technique

1. Prior locator matcher (Water, VISTA, or Edit-Distance XPath) produces top-10 candidates (capped
   at 10 for GPT-3.5 token budget).
2. LLM selects the best candidate and **must provide an explanation citing which attributes it
   matched** (e.g., "matched on id and visible text").
3. **Validator**: for each cited attribute, checks whether the chosen element is the most similar
   candidate on that attribute. Position uses Euclidean distance; size uses area difference; other
   attributes use Levenshtein.
4. **Explanation Consistency (EC)** = fraction of cited attributes that are verified consistent.
5. If EC < 1 → self-correction prompt: "your explanation is inconsistent with your selection on
   these attributes, please reconsider."
6. Run 4 times, keep best. Best combination: Edit-Distance XPath + ChatGPT.

### Relevance to this framework

This is the most directly applicable technique for the agent's locator-replacement step:

- **Cite-your-evidence then verify**: The LLM should state which DOM attributes support its locator
  choice. The framework can then verify each claim against the live DOM. Inconsistent claims
  → higher evidence_conflict score (factor 2 in the risk rubric).
- **Self-correction loop**: If the agent's stated reason doesn't hold, re-prompt before making the
  recovery decision. This can reduce false-heals without an extra post-hoc check.
- **Directly applicable to evidence_conflict factor**: If the agent says "I found a matching element
  by aria-label" but no such aria-label exists on the candidate element in the DOM, that is a
  direct evidence conflict → risk factor 2 = 2 (High).

---

## E. VISTA (Stocco et al. 2018)

No public code found. Uses **Fast Normalized Cross Correlation** (Briechle & Hanebeck 2001) to
screenshot-match the target element on the new page. Pure visual, no DOM. Relevant as a comparison
tool only. Framework does not need to implement it.

---

## F. Brisset et al. 2022, Semter (Qi et al. 2023)

No public code found for either. Brisset uses flexible tree matching for large-scale broken
locators; Semter uses semantic + local-exploration repair. Neither has a confirmed public
implementation.

---

## G. De-flake (Ziftci & Cavalcanti 2020)

Google-internal. Automatically locates root causes of flaky tests in code using static and dynamic
analysis. No public implementation. The root-cause taxonomy (network/timing/resource/order
dependency) informs the failure-category design but cannot be directly reused.

---

## Recommended implementation priorities

| Priority | What to build | Source | Estimated effort |
|---|---|---|---|
| **P1 — HIGH** | Similo-based candidate ranking: given the agent's proposed replacement locator, score it and all matching DOM candidates with the 14-attribute formula to auto-populate `target_ambiguity` | Similo2 WidgetLocator.java | Medium — port scoring to Java utility class |
| **P1 — HIGH** | Adopt `{role, text, aria}` semantic query format in the agent prompt | Malhotra 2026 | Low — update DiagnosisAgent prompt template |
| **P2 — HIGH** | Explanation-consistency check: require the agent to cite attributes, verify claims against DOM, re-prompt if inconsistent | Xu et al. 2023 | Medium — add post-processing step in agent step handler |
| **P3 — MEDIUM** | Use Malhotra's identity-oracle pattern (mark target with attr before fault injection) as an independent validation layer | Malhotra 2026 | Low-Medium — add to scenario reset/verify step |
| **P4 — MEDIUM** | Add Healenium as the B1 (rules-only) baseline instead of a hand-coded rule engine | Healenium | Medium — integrate `SelfHealingDriver.create()` in B1 DriverFactory path |
| **P5 — LOW** | Self-correction loop (re-prompt if EC < 1) | Xu et al. 2023 | Medium — adds one extra LLM call per recovery |

---

## Notes on what the Malhotra 2026 paper is NOT

The proposal cited "about 26% false heals" and "133 broken selectors across Supabase Studio and
Grafana". The actual paper reports:
- Supabase: 65 perturbations (53 common), **not 133 selectors**. The 133 may refer to an earlier
  preprint or a combined count across all tiers.
- Grafana: 80 perturbations separately.
- False-heal rate of 0.26 is **confirmed** for the LLM DOM-healer on the 53 Supabase perturbations.
- The paper's title has changed from the proposal's citation to "Cross-Layer Observability for
  LLM-Assisted Test Automation: A Reference Architecture and Web Feasibility Study."

This should be re-verified against the final published JSS article when institutional access
is available.
