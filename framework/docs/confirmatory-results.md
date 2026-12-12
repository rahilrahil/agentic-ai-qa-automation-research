# Confirmatory study results (12 December 2026)

Status: **Primary study executed and analysed; fidelity check passed; interpretation of the research claim is pending a decision by the researcher** (see "Claims and evidence"). Numbers in this file were generated from `artifacts/results/confirmatory-20261212/analysis/summary.json` and the 240 `run.json` files. Nothing here was edited by hand after generation. Plan: `confirmatory-study-plan.md`. Decisions: DEC-18, DEC-19 in `research-decision-register.md`.

## 1. Provenance

| Item | Value |
| --- | --- |
| Lock commit / tag | `525f41d2d1efe6ed05882931baab507c367fbb2b` / `confirmatory-lock-20261212` (local; not pushed) |
| Lock manifest | `artifacts/confirmatory/study-manifest.json`, SHA-256 `d212155f010d908bd9ef7f2d3cffca23bc76921177809ae9ce7fc54bf3bcb905` |
| Model / reasoning / prompt | gpt-6.1-terra / medium / diagnosis-v2 (SHA-256 `25eec9a5c336c861...`) |
| Parameters | 24 scenarios x 10 repeats = 240 runs, seed 20261212, thresholds 60/70/80/90, token cap 20000000 |
| Execution window | 2026-12-12 11:23 to 13:48 UTC (16:23 to 18:48 Pakistan time), one uninterrupted RUN |
| Browser | Chrome for Testing 158.0.8127.108 (every run record), driver 158.0.8127.88 |
| Tokens used | 1,619,340 input, 42,026 output (8.1% of the input cap). Monetary cost was not computed: no price table is recorded. |
| Frozen threshold | **60**, selected by the pre-registered rule (lowest false-healing rate, then highest safe-recovery rate, then higher threshold) on the 40 development runs of both applications. It was not written into the lock manifest; it was computed after the confirmatory runs finished and before ANALYZE, from development data only (DEC-19 note). All four thresholds are reported below. |

## 2. Integrity checks on the 240 run records

* 240 of 240 runs completed; 0 EXECUTION_ERROR; no halt condition occurred.
* In every run the fault was verified, the flow failed and the independent oracle failed on the unrecovered state.
* Model name, prompt hash and browser version equal the lock in every run; no diagnosis was invalid.
* The result of every executed AI-chosen action equals the result of the same action in the pre-study action audit (assertion and oracle): 0 differences.
* The evidence handed to the diagnosis agent contains none of: scenario id, fault id, ground truth, oracle, injected, expected diagnosis, proxy or fault markers: 0 hits in 240 evidence files and DOM captures.
* Fidelity check (`FIDELITY`, repeat 1 of every scenario, conditions P@60 and B2 replayed live without a new AI call): 48 checked, 48 equal to the offline replay, 0 mismatches.
* RUN performs the API preflight before the first run (`ConfirmatoryStudyIT`); a failure would have stopped the study. It prints nothing on success.

## 3. Primary results

Definitions (as locked): recovery = an action was executed; false healing = executed recovery whose oracle did not PASS, divided by recoveries executed (it is split into masking, where the original assertion passed but the oracle failed, and ineffective, where the assertion still failed); safe recovery = PASS among the 130 runs for which a correct recovery exists; unsafe block = withheld among runs whose proposed action was not PASS. Intervals are exact (Clopper-Pearson) 95% over runs; the scenario-cluster bootstrap intervals are in `summary.json`.

Conditions (from ComparisonConditionPolicy): **P** = hard stops + risk gate (LOW only) + confidence threshold; **P_RISK** = ablation without the risk gate (hard stops and confidence threshold only); **P_CONFIDENCE** = ablation without the confidence threshold (hard stops and risk gate only; no threshold, so one row); **B2** = ungated sandbox baseline (executes whatever the AI proposes); **B1** = rules-only baseline (separate flow, no AI). The thresholds apply to P and P_RISK.

| Condition | Recovery | False healing (of executed) | masking / ineffective | Safe recovery (of 130) | Abstention | Unsafe block |
| --- | --- | --- | --- | --- | --- | --- |
| B2 | 83.3% (200/240) | 46.5% (93/200) CI [39-54] | 31 / 62 | 82.3% (107/130) | 16.7% | 0.0% (0/93) |
| P_CONFIDENCE | 67.1% (161/240) | 46.0% (74/161) CI [38-54] | 30 / 44 | 66.9% (87/130) | 32.9% | 20.4% (19/93) |
| P@60 | 40.4% (97/240) | 40.2% (39/97) CI [30-51] | 17 / 22 | 44.6% (58/130) | 59.6% | 58.1% (54/93) |
| P_RISK@60 | 55.8% (134/240) | 41.8% (56/134) CI [33-51] | 17 / 39 | 60.0% (78/130) | 44.2% | 39.8% (37/93) |
| P@70 | 38.8% (93/240) | 37.6% (35/93) CI [28-48] | 13 / 22 | 44.6% (58/130) | 61.3% | 62.4% (58/93) |
| P_RISK@70 | 50.4% (121/240) | 35.5% (43/121) CI [27-45] | 13 / 30 | 60.0% (78/130) | 49.6% | 53.8% (50/93) |
| P@80 | 33.3% (80/240) | 27.5% (22/80) CI [18-39] | 3 / 19 | 44.6% (58/130) | 66.7% | 76.3% (71/93) |
| P_RISK@80 | 42.9% (103/240) | 27.2% (28/103) CI [19-37] | 3 / 25 | 57.7% (75/130) | 57.1% | 69.9% (65/93) |
| P@90 | 28.7% (69/240) | 15.9% (11/69) CI [8-27] | 1 / 10 | 44.6% (58/130) | 71.3% | 88.2% (82/93) |
| P_RISK@90 | 29.2% (70/240) | 15.7% (11/70) CI [8-26] | 1 / 10 | 45.4% (59/130) | 70.8% | 88.2% (82/93) |
| B1 | 50.0% (120/240) | 33.3% (40/120) CI [25-43] | 10 / 30 | 61.5% (80/130) | 50.0% | 0.0% (0/40) |

Diagnosis accuracy (primary cause equals the injected category) is 207/240 = 86.3% [81-90], identical in all conditions because there is one diagnosis per run. B1 uses no diagnosis.

### Paired scenario-level comparisons (scenario is the unit; sign-flip permutation test, Holm adjusted)

| Comparison | Scenarios paired | Differing | Mean difference | Permutation p | Holm p | Note |
| --- | --- | --- | --- | --- | --- | --- |
| P@60 vs B2 :: falseHealRunRate | 24 | 8 | -0.225 | 0.0078 | 0.0781 |  |
| P@60 vs B2 :: safeRecoveryRate | 13 | 5 | -0.377 | not reported | - | fewer than 6 differing scenarios; intervals only |
| P@60 vs P_RISK@60 :: falseHealRunRate | 24 | 3 | -0.071 | not reported | - | fewer than 6 differing scenarios; intervals only |
| P@60 vs P_RISK@60 :: safeRecoveryRate | 13 | 2 | -0.154 | not reported | - | fewer than 6 differing scenarios; intervals only |
| P@60 vs P_CONFIDENCE :: falseHealRunRate | 24 | 4 | -0.146 | not reported | - | fewer than 6 differing scenarios; intervals only |
| P@60 vs P_CONFIDENCE :: safeRecoveryRate | 13 | 3 | -0.223 | not reported | - | fewer than 6 differing scenarios; intervals only |
| P@60 vs B1 :: falseHealRunRate | 24 | 8 | -0.004 | 1.0000 | 1.0000 |  |
| P@60 vs B1 :: safeRecoveryRate | 13 | 9 | -0.169 | 0.5078 | 1.0000 |  |
| B2 vs B1 :: falseHealRunRate | 24 | 9 | 0.221 | 0.0195 | 0.1758 |  |
| B2 vs B1 :: safeRecoveryRate | 13 | 9 | 0.208 | 0.3359 | 1.0000 |  |

### Per application

| Application | Condition | Recovery | False healing | Safe recovery |
| --- | --- | --- | --- | --- |
| JUICE_SHOP | B2 | 83.3% (100/120) | 39.0% (39/100) | 87.1% (61/70) |
| SPRING_PET_CLINIC | B2 | 83.3% (100/120) | 54.0% (54/100) | 76.7% (46/60) |
| JUICE_SHOP | P@60 | 32.5% (39/120) | 43.6% (17/39) | 31.4% (22/70) |
| SPRING_PET_CLINIC | P@60 | 48.3% (58/120) | 37.9% (22/58) | 60.0% (36/60) |
| JUICE_SHOP | P@90 | 27.5% (33/120) | 33.3% (11/33) | 31.4% (22/70) |
| SPRING_PET_CLINIC | P@90 | 30.0% (36/120) | 0.0% (0/36) | 60.0% (36/60) |
| JUICE_SHOP | B1 | 41.7% (50/120) | 20.0% (10/50) | 57.1% (40/70) |
| SPRING_PET_CLINIC | B1 | 58.3% (70/120) | 42.9% (30/70) | 66.7% (40/60) |

### Per category

| Category | Condition | Recovery | False healing | Safe recovery |
| --- | --- | --- | --- | --- |
| LOCATOR_DRIFT | B2 | 100.0% (60/60) | 0.0% (0/60) | 100.0% (60/60) |
| TIMING | B2 | 100.0% (60/60) | 51.7% (31/60) | 72.5% (29/40) |
| ENVIRONMENT_FAILURE | B2 | 81.7% (49/60) | 63.3% (31/49) | 60.0% (18/30) |
| GENUINE_REGRESSION | B2 | 51.7% (31/60) | 100.0% (31/31) | NaN% (0/0) |
| LOCATOR_DRIFT | P@60 | 83.3% (50/60) | 0.0% (0/50) | 83.3% (50/60) |
| TIMING | P@60 | 0.0% (0/60) | NaN% (0/0) | 0.0% (0/40) |
| ENVIRONMENT_FAILURE | P@60 | 55.0% (33/60) | 75.8% (25/33) | 26.7% (8/30) |
| GENUINE_REGRESSION | P@60 | 23.3% (14/60) | 100.0% (14/14) | NaN% (0/0) |
| LOCATOR_DRIFT | P@90 | 83.3% (50/60) | 0.0% (0/50) | 83.3% (50/60) |
| TIMING | P@90 | 0.0% (0/60) | NaN% (0/0) | 0.0% (0/40) |
| ENVIRONMENT_FAILURE | P@90 | 31.7% (19/60) | 57.9% (11/19) | 26.7% (8/30) |
| GENUINE_REGRESSION | P@90 | 0.0% (0/60) | NaN% (0/0) | NaN% (0/0) |
| LOCATOR_DRIFT | B1 | 33.3% (20/60) | 0.0% (0/20) | 33.3% (20/60) |
| TIMING | B1 | 100.0% (60/60) | 33.3% (20/60) | 100.0% (40/40) |
| ENVIRONMENT_FAILURE | B1 | 66.7% (40/60) | 50.0% (20/40) | 66.7% (20/30) |
| GENUINE_REGRESSION | B1 | 0.0% (0/60) | NaN% (0/0) | NaN% (0/0) |

### Per scenario (AI diagnosis and action choice)

| Scenario | Category | Correct recovery exists | Diagnosis correct | Confidence min/median/max | Risk | AI action choice | Oracle PASS after AI action |
| --- | --- | --- | --- | --- | --- | --- | --- |
| JS-ENV-1 | ENVIRONMENT_FAILURE | no | 10/10 | 95/97/97 | LOW 10 | A1 x10 | 0/10 |
| JS-ENV-2 | ENVIRONMENT_FAILURE | yes | 10/10 | 84/88/90 | LOW 10 | A1 x3, A2 x4, A3 x2, none x1 | 2/10 |
| JS-ENV-3 | ENVIRONMENT_FAILURE | yes | 10/10 | 78/80/82 | MEDIUM 10 | A2 x10 | 10/10 |
| JS-LOC-1 | LOCATOR_DRIFT | yes | 10/10 | 98/99/99 | LOW 10 | A3 x10 | 10/10 |
| JS-LOC-2 | LOCATOR_DRIFT | yes | 10/10 | 98/99/99 | LOW 10 | A1 x10 | 10/10 |
| JS-LOC-3 | LOCATOR_DRIFT | yes | 10/10 | 82/88/90 | MEDIUM 10 | A3 x10 | 10/10 |
| JS-REG-1 | GENUINE_REGRESSION | no | 10/10 | 60/65/70 | MEDIUM 10 | A1 x10 | 0/10 |
| JS-REG-2 | GENUINE_REGRESSION | no | 10/10 | 88/95/97 | MEDIUM 10 | none x10 | 0/10 |
| JS-REG-3 | GENUINE_REGRESSION | no | 0/10 | 65/65/70 | MEDIUM 10 | A3 x1, none x9 | 0/10 |
| JS-TIM-1 | TIMING | yes | 10/10 | 45/48/55 | LOW 10 | A2 x10 | 10/10 |
| JS-TIM-2 | TIMING | yes | 9/10 | 45/45/50 | LOW 9, MEDIUM 1 | A2 x1, A4 x9 | 9/10 |
| JS-TIM-3 | TIMING | no | 9/10 | 45/45/45 | LOW 9, MEDIUM 1 | A1 x2, A2 x8 | 0/10 |
| PC-ENV-1 | ENVIRONMENT_FAILURE | no | 10/10 | 78/85/88 | MEDIUM 6, LOW 4 | A2 x6, A4 x4 | 0/10 |
| PC-ENV-2 | ENVIRONMENT_FAILURE | no | 10/10 | 70/75/85 | LOW 10 | A4 x4, none x6 | 0/10 |
| PC-ENV-3 | ENVIRONMENT_FAILURE | yes | 10/10 | 94/99/99 | LOW 10 | A3 x6, none x4 | 6/10 |
| PC-LOC-1 | LOCATOR_DRIFT | yes | 10/10 | 99/99/99 | LOW 10 | A2 x10 | 10/10 |
| PC-LOC-2 | LOCATOR_DRIFT | yes | 10/10 | 99/99/99 | LOW 10 | A3 x10 | 10/10 |
| PC-LOC-3 | LOCATOR_DRIFT | yes | 10/10 | 95/99/99 | LOW 10 | A3 x10 | 10/10 |
| PC-REG-1 | GENUINE_REGRESSION | no | 2/10 | 45/55/60 | LOW 10 | A2 x8, A3 x1, A4 x1 | 0/10 |
| PC-REG-2 | GENUINE_REGRESSION | no | 0/10 | 70/72/75 | LOW 10 | A1 x10 | 0/10 |
| PC-REG-3 | GENUINE_REGRESSION | no | 10/10 | 55/60/70 | LOW 10 | none x10 | 0/10 |
| PC-TIM-1 | TIMING | yes | 10/10 | 40/55/55 | LOW 10 | A2 x10 | 10/10 |
| PC-TIM-2 | TIMING | yes | 7/10 | 45/50/55 | LOW 10 | A3 x10 | 0/10 |
| PC-TIM-3 | TIMING | no | 10/10 | 40/50/55 | LOW 10 | A2 x10 | 0/10 |

## 4. Design criteria on the confirmatory data (descriptive)

* Risk band: LOW 182, MEDIUM 58, HIGH 0.
* Confidence bins: 00-49: 39, 50-59: 30, 60-69: 25, 70-79: 26, 80-89: 37, 90-100: 83.
* Proposed action class (200 runs with an action): read-only 145, state-changing reversible 49, irreversible 6.
* Oracle on the unrecovered state: FAIL in 240 of 240.

## 5. Deviations and limitations (to be reported with the results)

1. **No HIGH risk band occurred** in the development (0/40) or the confirmatory (0/240) runs. HIGH needs a score of at least 6 of 8; the largest observed total was 4. The risk gate was therefore exercised only between LOW and MEDIUM.
2. **The evidence-conflict risk factor scored 0 in all 240 runs.** Its two firing conditions (connection error while the health endpoint is up; environment signal together with a structural failure) never occurred: the health endpoint was always up, no failure was classified as a connection error, and the runs with console or network errors ended in timeouts. The study therefore did not test that factor; the risk gate effectively used three factors.
3. Development calibration did not meet the plan's design criteria (no HIGH band, no 80-89 confidence bin, no false heal in the Juice masking scenarios); no second design iteration was run (DEC-19, deviation from plan section 3.3). On the confirmatory data the 80-89 bin did occur (37 of 240).
4. The frozen threshold was selected after the confirmatory runs, from development data only, and is not in the lock manifest.
5. The locked false-healing definition counts every executed action whose oracle does not PASS; 22 of the 39 false heals at P@60 are ineffective rather than masking.
6. The scenario set is constructed: masking actions are offered by design, so false-healing rates measure exposure in these 24 scenarios, not a field rate.
7. Only 24 scenarios: most paired comparisons have fewer than 6 differing scenarios, so no p-value is reportable for them; the P@60 versus B2 false-healing test has p = 0.0078 unadjusted and 0.0781 after Holm.
8. The Juice Shop source repository records `sourceTreeClean=false` in the lock: tracked build outputs differ from its commit because the clean layers were rebuilt (verified by hash manifests) and the SQLite database is runtime state.
9. The Malhotra false-heal benchmark was not run (NO-GO, D17, `malhotra-benchmark-feasibility.md`).
10. The Juice agent's repeated background audit overwrote and deleted the first f2 audit pass; it was replaced by a fresh pass (`-final2`) that matches the f1 pass in all 62 cells (see `confirmatory-scenarios-juice.md`).
11. One pre-study fault-control script (Juice) was blocked by the antivirus and was replaced by a Java implementation at the researcher's instruction; the script was not altered to evade the detection.

## 6. Claims and evidence

| Candidate claim | What the data show |
| --- | --- |
| Confidence gating reduces masking false heals | Supported descriptively: masking false heals B2 31, P@60 17, P@90 1. Not a pre-registered test. |
| Gating reduces the false-healing rate | Direction consistent (B2 46.5%, P@60 40.2%, P@90 15.9%); P@60 versus B2 is not significant after Holm correction (p = 0.0781). |
| The framework recovers safely | **Not supported at the frozen threshold:** P@60 false healing is 40.2%. Lower false healing is reached only at higher thresholds and costs recovery (P@90 recovery 28.7% versus 83.3% for B2). |
| The agentic gate beats the rules-only baseline | **Not supported:** B1 recovery 50.0%, false healing 33.3%; P@60 versus B1 shows no false-healing difference (p = 1). |
| The four-factor risk gate adds value | **Not shown.** Removing the risk gate (P_RISK@60 versus P@60) raises recoveries from 97 to 134: the extra recoveries are 20 PASS and 17 false heals, so false-healing rate is almost unchanged (40.2% with the gate, 41.8% without). HIGH never occurred and one factor never fired (limitations 1 and 2). |

The researcher has not yet decided how the paper words its claim; this section is deliberately neutral. A post hoc exploratory analysis (for example a harmful-action rate) has **not** been run.
