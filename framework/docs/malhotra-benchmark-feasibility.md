# Malhotra (2026) false-heal benchmark: feasibility check (12 December 2026)

**Decision (D17): NO-GO for running P and B2 on the benchmark inside this study.** This is a recorded
outcome of a feasibility check, not an omission. The like-for-like comparison with the benchmark
therefore remains an open item and is **not** claimed anywhere in the study report.

## What was read (read-only; nothing was downloaded to disk or executed)

Hugging Face `SuneetM/false-heal-benchmark` (card, file tree, `BENCHMARK_RESULTS.md`,
`HARNESS_CHAOS_README.md`), GitHub `SuneetMalhotra/agent-harness` (README, tags, `chaos/` listing, the
first ~40 000 characters of `paper.md`). Not read: the generator/scorer scripts, `ARTIFACTS.md`, the rest
of the paper, the Zenodo record. Statements about the paper beyond its first 40 000 characters come from a
model-extracted summary and must be re-checked against the paper before citing.

## Findings

| Question | Finding |
|---|---|
| Case content | A perturbation record holds id, url, brittle selector, difficulty band, mutation and a ground-truth element (tag, role, text, aria-label, centroid, box). Stored DOM snapshots or screenshots are **not listed**. The application name is implied by the file name. |
| Offline evaluation | Published aggregates can be re-tallied from the stored result files. Scoring a **new** resolver (P or B2) needs the live page: the harness README runs the resolver cascade against the running application, and perturbations are generated against live Supabase Studio (`supabase start`, localhost:54323) and Grafana (Docker). |
| Definitions | Success: the resolved element matches the ground truth (centroid within the box and text/role match; the results file also says "success = the resolved element IS that node"). False heal: the resolver resolved a different element. The article uses "miss" where this study uses abstention. Ground truth comes from a persistent data-truth attribute set before the mutation. |
| Licence | MIT (dataset and code); the article text is excluded from the code licence. Target-application licences are not discussed. |
| Size | Dataset 314 kB (JSON and Markdown); 133 cases (53 or 56 Supabase depending on table, 80 Grafana) plus a third portfolio file. |
| Local prerequisites on this machine | Docker is installed. The Supabase CLI is not installed. The harness is TypeScript; this framework is Java/Selenium and has no adapter. |

## Why no-go

1. **No offline route for P and B2.** Without stored DOM snapshots, running P and B2 means re-creating the
   benchmark's live applications and perturbations and feeding each case to a Java adapter that does not
   exist.
2. **Third-party code execution.** Reproducing the perturbations means running the benchmark repository's
   TypeScript generator and scorer and pulling large container images. The project rules restrict
   executing downloaded code from an unvetted third-party source, and none was run here; vetting every script
   was judged disproportionate for one secondary comparison.
3. **Scope.** A faithful port of the benchmark's identity oracle into the Java framework is a separate
   study; doing it hurriedly would risk a result that is not comparable with the published one.

## What this means for the study report

- No P-versus-B2 result on the Malhotra benchmark is reported. The controlled-scenario comparison of P
  and B2 (same scenarios, same stored diagnoses) is the direct evidence the study provides.
- Numbers from the benchmark may be cited only as published, with the discrepancies below.
- Reproducing the benchmark with P and B2 is listed as future work, with the prerequisites above.

## Discrepancies in the published figures (found during this check; relevant to the pilot paper)

1. Supabase denominators: 65 perturbations, 56 resolved on scoring load, 53 resolved by all four
   resolvers; tables mix N = 56 and N = 53.
2. Healenium: `BENCHMARK_RESULTS.md` reports 21% (12/57) recovery and 0.79 false-heal; the dataset card and
   the paper summary report 23% (12/53) and 0.77. The pilot paper's 77% figure matches the second pair and
   is therefore confirmed as one of two published values, not as the only one.
3. LLM (Claude) on Supabase: 63% (35/56) in one table, 62% (35/56) in another, 62% (33/53) in the paper
   summary.
4. The abstract's Hermes-3 range (55 to 66%) does not appear in any table (tables show 64% and 55%).
5. A later tag (`v1.5.3-jss-inpractice`) exists and mentions a correction; whether the Hugging Face files
   match it was not checked.
6. `results.json` and the "29/30" figure are a TodoMVC run, not the 133-case benchmark.

Consequence for the pilot paper: the statement that the 77% primary source "is still to be verified" can
be refined to "reported as 0.77 (23%, 12/53) by the dataset card, and as 0.79 (21%, 12/57) in the
benchmark results file"; the paper has not been changed in this step.
