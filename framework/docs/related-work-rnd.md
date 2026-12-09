# Related Work — Research & Implementation Survey
**Date:** 5 December 2026  
**Purpose:** Map cited proposal papers and broader 2025–26 landscape to public implementations; identify what can be adapted into this framework.

---

## Framework context (what we have now)

| Component | Current implementation | Key limitation |
|-----------|----------------------|----------------|
| Evidence package | failedStep, errorMessage, stackTrace, intendedAction, DOM/a11y, screenshotPath, envStatus, runHistory | Static evidence; no visual diff, no structural DOM delta |
| Diagnosis | Single-shot JSON classification → gpt-5.6-luna (OpenAI Responses API, reasoning=medium, deadline=20s) | No few-shot examples, no chain-of-thought, no explanation-consistency check |
| Risk rubric | 4-factor 0–8 score from pre-approved `risk-facts-review.properties` file | Scores are hand-authored per scenario, not auto-extracted from DOM/evidence |
| Locator recovery | Hardcoded pre-approved CSS selectors per scenario callback | Static; no dynamic ranking of candidate replacements |
| Safety gate | threshold (60/70/80/90%) + Low risk + hard-stop + scenario permission | Threshold selected from pilot data, not from principled calibration study |
| Oracle | Fixed postcondition (PASS/FAIL/UNKNOWN) per scenario | UNKNOWN is a valid but uninformative outcome |

---

## Paper-by-paper findings

---

### A. Healenium (EPAM Systems — production tool)
**GitHub (web client):** https://github.com/healenium/healenium-web — Apache-2.0, Java/Maven, 202 stars, production-grade  
**GitHub (backend):** https://github.com/healenium/healenium-backend — Spring Boot + PostgreSQL

**Core technique:**
- LSC (Longest Common Subsequence) over DOM tree paths. When a locator fails: catches `NoSuchElementException`, retrieves last-successful XPath from PostgreSQL, applies LCS comparison against current page DOM, scores candidates, applies healed locator if score ≥ `score-cap` (default **0.6**).
- Thin decorator: `SelfHealingDriver.create(delegate)` — zero test code changes needed.
- `@DisableHealing` annotation disables healing on specific methods (critical for negative assertions).
- **Measured false-heal rate (Malhotra 2026): 0.77** — the highest of all compared methods. LLM-based healing = 0.26. This is the key number for Section 2 of the KJCIS paper.

**Relevance to this framework:**
- Healenium is the ideal **additional comparison point between B1 (rules-only) and B2 (ungated agent)** — it represents "automated heuristic repair without LLM or risk gate." Including it strengthens the paper's argument that the LLM + risk gate combination is necessary.
- `@DisableHealing` pattern → add `@NoAgentIntervention` flag to `EvidenceContext` for oracle/assertion steps.
- `score-cap=0.6` is a production-calibrated threshold, directly comparable to the pilot-measured confidence threshold.

**Maven dependency:**
```xml
<dependency>
  <groupId>com.epam.healenium</groupId>
  <artifactId>healenium-web</artifactId>
  <version>3.7.0</version>
</dependency>
```

---

### B. Similo — Similarity-based web element localization (Nass et al., TOSEM 2023)
**arXiv preprint:** https://arxiv.org/abs/2208.00677  
**Replication code (Similo2):** https://github.com/michelnass/Similo2 — Java, 6 stars

**Core technique — 14-parameter weighted similarity (fully specified, directly implementable):**

| Attribute | Comparison | Weight |
|---|---|---|
| Tag, Id, Name, IsButton | Exact match (equalsIgnoreCase) → 0 or 1 | **1.5** |
| Visible Text, Neighbor Texts | Exact / shared-words ratio | **1.5** |
| Class, HRef, Alt, Abs XPath, ID-relative XPath | Normalized Levenshtein distance | 0.5 |
| Area (w×h) | Euclidean distance, normalized | 0.5 |
| Shape (w/h) | Euclidean distance, normalized | 0.5 |
| Location (corner distance) | 1 at 0px offset → 0 at ≥100px | 0.5 |

Score = Σ(result × weight) / Σ(weight). **~3ms per element**. Similo failed 72/598 elements (12%) vs next-best tool 211/598 (35%).

**Directly usable Selenium 4 Java wrapper (found by agent-1):**  
`github.com/ast-fortiss-tum/web-element-localization-using-similo-like-approaches` — MIT, Java, Selenium 4.  
Drop-in usage: `driver.findElement(Similocator.similo(By.id("x")))` — wraps the full 14-attribute scoring algorithm as a Selenium locator strategy with MySQL storage for baseline snapshots.  
This eliminates the ~100-line from-scratch implementation; fork this repo instead.

**Relevance to this framework:**
- Ideal **pre-filter before the LLM call**: at locator failure time, rank all DOM elements, pass top-3 scored candidates + their scores to the agent's evidence package.
- The score gap between top-1 and top-2 candidates directly gives the value of risk rubric **Factor 1 (target ambiguity)** — no manual scoring needed.
  - top-1 score >> top-2 → ambiguity = 0 (single intent match)
  - top-1 score ≈ top-2 → ambiguity = 1 or 2 (plausible alternatives)
- Implements in ~100 lines of Java OR use the fortiss Java wrapper directly.

---

### C. TRACE — Agent-based context extraction (Tu et al., APSEC 2025)
**GitHub:** ❌ Not found (404 on all paths; likely not yet released)

**Technique:** Repository-level LLM-based test repair — extracts test code, related production code, and change history as context before proposing a repair. This is a *static analysis* approach, not runtime Selenium diagnosis.

**Relevance:** Confirms that *what context the agent sees* determines repair quality. Suggests adding the Selenium step source code to the evidence package, not just the runtime failure data. The concept of "bounded context extraction" (what the agent is allowed to see) maps directly onto the evidence package design.

---

### D. Semter — Semantic test repair (Qi et al., FSE 2023)
**GitHub:** ❌ Not found  
**Technique:** Semantic similarity + local DOM crawling for locator repair. Uses natural-language labels, ARIA roles, and contextual semantics rather than pure structural attributes. Evaluated on 6 applications.  
**Relevance:** Confirms that semantic labels (button text, aria-label, placeholder) need to be first-class attributes in element scoring — which Similo also captures with high weight on `Visible Text`. The LLM agent already does this implicitly via the DOM snapshot.

---

### E. VISTA — Visual web test repair (Stocco et al., FSE 2018)
**GitHub:** https://github.com/saltlab/vista — Apache-2.0, Java/Maven, 8 stars

**Core technique:**
- OpenCV template matching (TM_CCOEFF_NORMED, threshold ≥ 0.99) + SIFT/FAST keypoint matching with RANSAC/LMedS as fallback.
- DOM fallback: maps element attributes → locators in Leotta et al. priority order: `id → name → linkText → //*[@attr='value']`.
- 3-tier repair: same-state visual match → DOM crawl → delete step.

**Relevance to this framework:**
- The **Leotta et al. attribute priority ordering** (`id > name > linkText > xpath[@attr]`) is directly applicable for validating proposed locator replacements — the agent should prefer the highest-priority stable attribute type.
- The 3-tier fallback maps cleanly onto: confident replacement → cautious replacement → abstain.
- Same Java/Maven stack as this framework — `AttributesComparator.java` is portable.
- Visual evidence (before/after screenshots) can be added to the evidence package as the `screenshotPath` field already exists; a visual diff comparison would go here.

---

### F. Flexible tree matching (Brisset et al., IST 2022)
**GitHub:** ❌ Not found (Elsevier 403, no public artifact)  
**Technique:** Approximate DOM tree matching across application versions using flexible subtree matching (tolerant to insertions/deletions around target node). Scales to large web apps.  
**Relevance:** A fast DOM tree diff (baseline DOM snapshot vs. current DOM) before the LLM call would expose structural change magnitude — large tree edit distance = environment/regression, small tree edit distance = locator drift. This would auto-feed risk Factor 2 (evidence conflict).

---

### G. Malhotra 2026 — LLM self-healing (CLOSEST RELATED STUDY)
**GitHub:** https://github.com/SuneetMalhotra/agent-harness — TypeScript, MIT  
**Zenodo:** DOI 10.5281/zenodo.20576685  
**HuggingFace dataset:** `SuneetM/false-heal-benchmark`

**Key numbers:**

| Method | Recovery rate | False-heal rate |
|---|---|---|
| Healenium | 23% (Supabase only) | **0.77** |
| Text heuristic | 20–34% | 0.57 |
| **LLM DOM-healer (claude-sonnet-4-6)** | **62–68%** | **0.26** |
| LLM DOM-healer (Hermes-3 8B) | 55–66% | n/r |

**Note:** Malhotra used **`claude-sonnet-4-6`** — the same model running this session — as their primary LLM.

**Benchmark details:**
- 133 broken selectors: 53 Supabase Studio + 80 Grafana
- 5 difficulty bands: class rename, id rename, DOM restructuring, sibling re-text, attribute stripping
- Identity oracle: marks each true target element before mutation; recovery valid only if resolved element has the same marked node
- "Uncheckable outcome" = unknown (not safe) — same design as this framework's oracle

**What this paper does NOT have (your novel contribution over it):**
1. Only locator drift — not timing, environment, genuine regression
2. No risk gate or confidence threshold
3. No explicit abstention (agent always attempts)
4. Single category vs four-category classification
5. No B2/P ablation matrix

**Direct integration opportunity:** Run this framework against the same 133 `chaos/`-generated broken selectors → direct head-to-head comparison with the closest published study for Section 6 of the paper.

---

### H. ChatGPT explanation-consistency (Xu et al., arXiv 2023)
**arXiv:** https://arxiv.org/abs/2312.05778 — PDF available  
**GitHub:** No code released

**Technique:** Uses ChatGPT to generate a natural-language explanation of why a locator is broken, then checks consistency between the explanation and the proposed fix. If the explanation and fix are inconsistent, the repair is rejected.  
**Relevance:** An explanation-consistency check as a second LLM pass in `BoundedFailureDiagnosisAgent` could reduce false classifications. The existing `evidenceReason` field in the diagnosis JSON is a step toward this — a second pass that verifies "does this reason actually match the evidence?" would catch hallucinated classifications.

---

### I. De-flake / Google (Ziftci & Cavalcanti, ICSME 2020)
**Public code:** ❌ Internal Google tool, never released. PDF available via Google Research.

**Root-cause taxonomy (5 categories, mapping to this proposal):**

| Google category | Maps to this proposal |
|---|---|
| Infrastructure failure | ✅ ENVIRONMENT_FAILURE |
| Concurrency / Timing | ✅ TIMING |
| Product failure | ✅ GENUINE_REGRESSION |
| Order-dependent test | ⚠️ Partial (UI state ordering, not in proposal scope) |
| Resource leak | ❌ Not in proposal (memory, file handles) |

**Key gap:** Google has no "locator drift" category — their tests use programmatic identifiers, not CSS/XPath locators. This confirms locator drift as a valid extension of the taxonomy specific to web UI testing.

---

### J. Parry et al. 2023 & 2025 — Flaky test detection
**GitHub:** ❌ Not found  
**IDoFT dataset ✅ PUBLIC:** https://github.com/TestingResearchIllinois/idoft (Java + Python, categorised flaky tests)

**Key findings:**
- Rerunning alone catches ~70% of flaky tests; combining with ML (Random Forest, Gradient Boosting) → ~85%.
- Best ML features: async calls, thread usage, file I/O, test-order dependencies.
- 2025 paper: "systemic flakiness" (co-occurring failures) looks like genuine regression — validation that environment failures and genuine regressions can be confused and are the hardest to distinguish.

**Relevance:** Validates the need for LLM-based diagnosis over simple retry (B1 vs B2 comparison). IDoFT's TD (time-dependent) and OSD (OS-dependent) categories align with the TIMING and ENVIRONMENT_FAILURE categories — usable as external reference taxonomy.

---

### K. Al Munyeem et al. 2026 — Intent-preserving regeneration (ICCTA 2026)
**GitHub:** ❌ Not found (too recent)  
**Technique:** Given a Selenium test failing due to DOM change, regenerates the locator using an LLM while preserving test intent — the LLM must target the same semantic element, not just a structurally similar one.  
**Relevance:** "Intent preservation" is exactly what the oracle verifies in this framework. Their approach of encoding intent (test purpose + semantic role + expected state change) as a structured field could be added to the evidence package, giving the agent an explicit intent contract to reason against.

---

### L. Yu et al. 2026 — Artifact-constrained agentic testing (COMPSAC 2026)
**GitHub:** ❌ Not found (too recent)

**How their constraint mechanism maps to this proposal:**

| Their approach | This proposal |
|---|---|
| Artifact-bound actions | Evidence package = agent's action space |
| Actuarial risk quantification | 0–8 risk rubric (Low/Medium/High) |
| Regulatory hard stops | Hard-stop conditions (regression signal, multiple targets, unsafe action) |

**Relevance:** This paper is the strongest available theoretical precedent for the bounded-agent + safety-gate design. No implementation needed — cite it as theoretical backing for the design decisions in Section 3.

---

## Broader 2025–26 LLM test-repair tools with public code

| Repo | Stars | Language | Approach | Use for this framework |
|---|---|---|---|---|
| `SuneetMalhotra/agent-harness` | 0 | TypeScript | LLM DOM healing, identity oracle, benchmark (Malhotra 2026 paper) | Run our framework against the 133-selector benchmark |
| `iman88/selenium-llm-integration` | 0 | **Java** | TestNG + OpenAI/Ollama self-healing locators | Direct port: same stack, same API |
| `michelnass/Similo2` | 6 | **Java** | 14-attribute similarity scorer | Integrate as locator pre-filter |
| `ast-fortiss-tum/web-element-localization-using-similo-like-approaches` | — | **Java** | Similo as a Selenium 4 locator strategy (`Similocator.similo(By...)`) | Drop-in wrapper; skip from-scratch implementation |
| `saltlab/vista` | 8 | **Java** | Visual + DOM attribute ordering | Port attribute priority ordering |
| `healenium/healenium-web` | 202 | **Java** | LCS + score-cap, production-grade | Add as comparison baseline (B-Healenium) |

**Available datasets:**

| Dataset | URL | Usable for |
|---|---|---|
| IDoFT | github.com/TestingResearchIllinois/idoft | External taxonomy reference |
| SuneetM/false-heal-benchmark | huggingface.co/datasets/SuneetM/false-heal-benchmark | Direct benchmark comparison |
| Malhotra chaos/ | github.com/SuneetMalhotra/agent-harness | Reproduce 133 broken selectors |

---

## Synthesis: how related work maps to this framework

> *This section will be completed once all agent results are in.*

### 1. Dynamic locator replacement (instead of hardcoded callbacks)
**Relevant tools:** Healenium, Similo, flexible tree matching, Semter  
**Gap addressed:** `OrangeHrmLocatorRecoveryCallback` and `JuiceShopTimingRecoveryCallback` use pre-approved static locators. A dynamic ranking step could score DOM candidates by similarity and pass the top-ranked one to the existing safety-gated recovery path.  
**Integration point:** `ApplicationRecoveryActionFactory` → new `SimilarityRankedLocatorStrategy`  
**Proposal constraint:** Recovery must propose "one unique locator replacement with the same role and accessible name." A similarity scorer produces ranked candidates; the agent still selects one — consistent with the proposal rule.

### 2. Evidence enrichment
**Relevant tools:** VISTA (visual diff), TRACE (repo context), flexible tree matching (DOM delta)  
**Gap addressed:** `EvidencePackage` currently has a screenshot path but no visual diff. Adding before/after DOM snapshots and a structural delta would give the LLM richer locator-drift signal.  
**Integration point:** `BrowserEvidenceCapture` → capture DOM snapshot at test start; `EvidencePackageBuilder` → add `domDelta` optional field.  
**Proposal constraint:** Evidence is "restricted to the proposal-approved evidence sources." Any new field requires a decision-register entry and supervisor sign-off before the held-out evaluation.

### 3. Prompt engineering
**Relevant tools:** Xu ChatGPT explanation-consistency, TRACE LLM context structuring, Malhotra prompting strategy  
**Gap addressed:** `DiagnosisPrompt.SYSTEM` is a single-shot instruction. Few-shot examples per failure category, plus an explanation-consistency self-check step, have been shown to improve LLM classification accuracy.  
**Integration point:** `DiagnosisPrompt` VERSION increment → add exemplars; optionally add a second-pass consistency check in `BoundedFailureDiagnosisAgent`.  
**Proposal constraint:** "Freeze provider/model, prompt, browser, and settings before evaluation." Prompt changes = new freeze point; must be versioned and re-piloted.

### 4. Confidence calibration methodology
**Relevant tools:** Malhotra 2026 (threshold selection from adversarial benchmark), Parry (feature-based flakiness prediction)  
**Gap addressed:** Threshold is selected from pilot confidence values (currently all below 60%). Malhotra's methodology for threshold selection from an adversarial benchmark is directly relevant.  
**Integration point:** No code change needed — the matrix data (`confidencePercent` per record) is already captured. Post-matrix analysis uses `ConfidenceThresholdSelector` logic.

### 5. Failure taxonomy alignment
**Relevant tools:** De-flake / Google (root-cause taxonomy), Parry (flaky test features)  
**Gap addressed:** The proposal's four categories (locator drift, timing, environment, genuine regression) should be compared against empirically validated taxonomies to check for coverage gaps.  
**Integration point:** No code change — this is a documentation/proposal-writing task.

### 6. Safety gating comparison
**Relevant tools:** Yu et al. 2026 (artifact-constrained agentic testing)  
**Gap addressed:** Their regulatory-constraint mechanism may offer ideas for hard-stop rules beyond the proposal's current four criteria.  
**Integration point:** `SafetyDecisionEngine` — extend the hard-stop condition list if aligned.

---

## Recommended next steps (post-matrix, pre-held-out)

| Priority | Action | Effort | Proposal impact |
|----------|--------|--------|-----------------|
| HIGH | Use `ast-fortiss-tum` Similo Java wrapper as locator pre-filter; auto-calculate target_ambiguity from score gap | Low (drop-in) | Removes manual rubric scoring for Factor 1; directly cited algorithm |
| HIGH | Compare Malhotra's false-heal rate (~26%) against pilot matrix results | Low (analysis only) | Direct comparison for the "Related work" section |
| HIGH | Adopt `{role, text, aria}` LLM evidence format from Malhotra's `intelligence.ts` for locator replacement requests | Low (prompt edit) | Empirically tested on 133 locator cases |
| MEDIUM | Add explanation-consistency check: require agent to cite DOM attributes → verify → re-prompt if EC < 1 (Xu et al.) | Medium | Reduces false-heal before risk gate fires; maps to `evidence_conflict` factor |
| MEDIUM | Add DOM snapshot delta to evidence package | Medium | Needs supervisor decision-register sign-off |
| MEDIUM | Add 2–3 few-shot examples to DiagnosisPrompt per failure category | Low | Needs pilot re-run to validate (new freeze point) |
| LOW | Align failure taxonomy with Google De-flake & Parry | Low (writing only) | Strengthens proposal Section 2 |
| LOW | Evaluate Healenium as a B2 baseline comparison point | High | Requires new scenario design |
