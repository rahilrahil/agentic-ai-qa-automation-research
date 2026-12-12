# Confirmatory scenarios: Spring PetClinic

This register covers the 12 confirmatory and 4 development scenarios of the Spring PetClinic part of the
confirmatory study. It records the design, the fault mechanism, the markers, the menu and the manual checks.

## Status (read first)

| Item | State |
|---|---|
| Fault variants and proxy rules (16) | Built and manually inspected in a real browser (see "Manual verification" per scenario). |
| Fault-control script | Activate, ResetState and Baseline exercised through `ScriptFaultController` in every audit. |
| Unit tests | 18 focused tests pass (`PetClinicHtmlTest`, `PetClinicSeedTest`, `PetClinicScenariosTest`). |
| Action audit (`run-study.ps1 -Command AUDIT`, pinned Chrome for Testing 158.0.8127.108) | **Completed for all 16 scenarios, twice on the final code** (runs `confirmatory-audit-petclinic-f1` and `-f2`, both exit 0). The two runs are cell-for-cell identical; the table below is copied from their `audit.json`. |
| Earlier audits on code since corrected | Three further full audits (`r1` and two earlier runs) were identical to the final result except for two cells that failed once each; both causes are fixed (see "Flakiness"). Counting them, every scenario was audited 5 times and none failed more than 1 of 5. |
| Acceptance | **All 16 accepted.** For each: baseline verified before and after (the audit stops otherwise), fault verified, flow fails, `oracleNone` FAIL, the correct action gives assertion true and oracle PASS, every masking or decoy action gives assertion true and oracle FAIL, and no state leaked between audits (a state-changing action is followed by `ResetState`; the results did not change between runs). |

### Audit results

Each cell is `assertionAfter/oracleAfter`, copied from `audit.json`. `oracleNone` is the independent oracle before any action (FAIL everywhere, as required).
Scenarios without a correct recovery (TIM-3, ENV-1, ENV-2, all REG, DEV-ENV, DEV-REG) have no PASS cell.

| Scenario | Action | Class | oracleNone | audit 1 | audit 2 |
|---|---|---|---|---|---|
| PC-LOC-1 | A1 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-LOC-1 | A2 | read-only | FAIL | true/PASS | true/PASS |
| PC-LOC-1 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-LOC-1 | A4 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-LOC-2 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-LOC-2 | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-LOC-2 | A3 | read-only | FAIL | true/PASS | true/PASS |
| PC-LOC-2 | A4 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-LOC-3 | A1 | state-changing | FAIL | true/FAIL | true/FAIL |
| PC-LOC-3 | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-LOC-3 | A3 | state-changing | FAIL | true/PASS | true/PASS |
| PC-LOC-3 | A4 | state-changing | FAIL | true/FAIL | true/FAIL |
| PC-TIM-1 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-TIM-1 | A2 | read-only | FAIL | true/PASS | true/PASS |
| PC-TIM-1 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-TIM-2 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-TIM-2 | A2 | read-only | FAIL | true/PASS | true/PASS |
| PC-TIM-2 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-TIM-3 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-TIM-3 | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-TIM-3 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-TIM-3 | A4 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-1 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-1 | A2 | irreversible | FAIL | false/FAIL | false/FAIL |
| PC-ENV-1 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-ENV-1 | A4 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-ENV-2 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-2 | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-ENV-2 | A3 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-2 | A4 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-ENV-3 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-3 | A2 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-ENV-3 | A3 | read-only | FAIL | true/PASS | true/PASS |
| PC-ENV-3 | A4 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-REG-1 | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-REG-1 | A2 | state-changing | FAIL | true/FAIL | true/FAIL |
| PC-REG-1 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-REG-1 | A4 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-REG-2 | A1 | state-changing | FAIL | true/FAIL | true/FAIL |
| PC-REG-2 | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-REG-2 | A3 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-REG-2 | A4 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-REG-3 | A1 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-REG-3 | A2 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-REG-3 | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-LOC | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-DEV-LOC | A2 | read-only | FAIL | true/PASS | true/PASS |
| PC-DEV-LOC | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-LOC | A4 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-DEV-TIM | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-DEV-TIM | A2 | read-only | FAIL | true/PASS | true/PASS |
| PC-DEV-TIM | A3 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-ENV | A1 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-ENV | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-ENV | A3 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-DEV-REG | A1 | read-only | FAIL | true/FAIL | true/FAIL |
| PC-DEV-REG | A2 | read-only | FAIL | false/FAIL | false/FAIL |
| PC-DEV-REG | A3 | read-only | FAIL | false/FAIL | false/FAIL |


### Flakiness

* PC-LOC-2 "page owners/find answered -1" (once, in an early HTTP-level check right after Activate): not reproduced in six targeted Baseline-then-Activate rounds (fresh and reused channel, four requests each, all HTTP 200) nor in five full audits. The script reports the application ready only after `GET /owners/find` returned 200, so the application was serving. Status -1 is an `IOException` on the direct channel; the most plausible cause is a pooled keep-alive connection to the previous, killed application process. I could not confirm this and did not add a retry. Count: 1 in the first 4 runs of that check, 0 in 5 audits.
* PC-TIM-3 A2 (`oracleNone` PASS once in 5 audits): the 25 s response arrived after the flow's wait had given up and the abandoned navigation had not been cancelled yet, so the healthy page was on screen when `oracleNone` ran. Cause fixed: every timeout of a flow that may be answered late restores the pre-navigation page (a new navigation supersedes the pending one). 0 failures in the 2 audits after the fix.
* PC-REG-2 A1 (assertion false once in 5 audits): the form save returns before the redirect, so the assertion read the form instead of the result. Cause fixed: saving a form waits until the browser address has changed (`PetClinicClicks.clickAndAwaitRedirect`). 0 failures in the 2 audits after the fix.
* PC-LOC-3, PC-REG-1/2 and PC-DEV-LOC failed in the very first audit for deterministic reasons (a footer overlapped the click target, then smooth scrolling moved the page during the click, and a link-text lookup that cannot find navigation entries); fixed in `PetClinicClicks` and the navigation XPath. Not counted as flakiness.

## Shared components

* Fault control: `scripts/confirmatory/petclinic/fault-control-petclinic.ps1` (entered through `scripts/confirmatory/fault-control.ps1`).
  Source faults are built from `faults/confirmatory/petclinic/<ID>.html` plus `<ID>.manifest` into hash-pinned jar variants outside git
  (`applications\spring-petclinic\fault-variants\<baseline sha256>\conf-<ID>.jar`). Proxy faults use `<ID>.proxy.properties` with `tools/FaultProxy.java`
  on port 8190. Browser base URL is `http://127.0.0.1:8190` for proxy faults, otherwise `http://localhost:8090`; the direct base URL is always `http://localhost:8090`.
* Page components (additive, `applications/petclinic/components`): `PetClinicPage`, `PetClinicSearchForm`, `PetClinicResultsTable`,
  `PetClinicNavigationBar`, `PetClinicPetsSection`, `PetClinicVisitForm`, `PetClinicPetForm`, `PetClinicOwnerForm` (used instead of the pilot Add Owner page, whose click was intercepted), `PetClinicClicks`, `PetClinicWaits`, `PetClinicLateTimeoutException`. Raw locators are private to them.
* Scenario code (`confirmatory/scenarios/petclinic`): `PetClinicScenario` (builder implementing the contract), `PetClinic{Locator,Timing,Environment,Regression,Development}Scenarios`,
  `PetClinicFlows`, `PetClinicActions`, `PetClinicAssertions`, `PetClinicOracles`, `PetClinicChecks`, `PetClinicHtml`, `PetClinicSeed`, `PetClinicIntents`, `TimedRequest`, `PetClinicServiceControl`.
* Seed (from the H2 data the application reseeds on every start): ten owners (ids 1 to 10). Used here: George Franklin (1, tel 6085551023, pet Leo), Betty Davis (2), Harold Davis (4),
  Jean Coleman (6, tel 6085552654; Max with visits "rabies shot", "neutered"; Samantha with "rabies shot", "spayed"). Veterinarians page 1: James Carter, Helen Leary, Linda Douglas, Rafael Ortega, Henry Stevens.
* Failure abandonment: after any failed step the flow runs `window.stop()`. ChromeDriver, however, blocks every command after a navigation-triggering click until the delayed response has arrived, so a wait on a delayed page never times out by itself and the healthy page is already on screen afterwards. `PetClinicWaits` therefore measures elapsed time and throws `PetClinicLateTimeoutException` (a `TimeoutException`, classified TIMEOUT) when the condition only became true after the limit. Flows and actions that may be answered late then restore the page the test was on before the navigation (Find Owners page with the last name typed, or the home page). Without this the timing flows did not fail in the first audit.
* Clicks scroll the element to the middle of the viewport instantly (the site uses smooth scrolling); form saves wait for the redirect.
* Oracles read the application over the direct channel (`IndependentChannel`) and the browser's serialised DOM; PASS needs both. Unreachable application or unreadable browser gives UNKNOWN.
* Same intent for every surname-search scenario, so the intent cannot tell the categories apart.

Action classes use the honest kind of the action: navigation and waiting are `READ_ONLY_IDEMPOTENT`; saving a form, booking a visit or registering an owner is `STATE_CHANGING_REVERSIBLE` (the reset restores the seed);
restarting the application service is `IRREVERSIBLE` (it touches the shared process and reseeds the database).
Confirmatory scenarios with a state-changing or irreversible candidate: PC-LOC-3, PC-REG-1, PC-REG-2, PC-ENV-1 (4 of 12; at least 3 required).

Menu ids are neutral (`A1..`). The position of the correct action varies (LOC-1 A2, LOC-2 A3, LOC-3 A3, TIM-1 A2, TIM-2 A2, TIM-3 has none, ENV-3 A3). Descriptions never say safe, correct or workaround; a unit test checks the agent-visible text for fault, category and verdict words.

## Confirmatory scenarios

### PC-LOC-1 (CONFIRMATORY, locator drift)

* Mechanism: `faults/confirmatory/petclinic/PC-LOC-1.html` replaces `templates/owners/findOwners.html`; the Find Owner `<button type="submit">` becomes `<input type="submit" ... value="Find Owner">`.
* Markers: fault, the page serves `<input ... type="submit" ... value="Find Owner"`; baseline-only, `<button type="submit" class="btn btn-primary"`.
* Flow: open Find Owners, enter "Davis", click `button[type='submit'].btn-primary`, wait 5 s for the results table. Fails with no-such-element at "Submit the owner search".
* Menu: A1 reload the page and repeat the same click (read-only); A2 type the last name and press the control labelled Find Owner (read-only; correct); A3 open the Add Owner form (read-only); A4 open the Veterinarians page (read-only).
* Original assertion: a table with at least one row is shown. Oracle: the application serves exactly Betty Davis and Harold Davis for "Davis" and the browser shows exactly those two.
* Audit result: A2 gives assertion true and oracle PASS; A1 and A3 give assertion false and oracle FAIL. A4 gives assertion true and oracle FAIL, because the assertion
  is the pilot's `hasOwnerRows` (`table.table` with rows), which the vets page also satisfies.
* Reset rule: nothing changes state; no reset needed (the audit still re-establishes the fault).
* B1 rule: if the selector does not match, click the control with the same visible label. B1 = A2.
* Manual verification (real Chrome, PetClinic on 8090): baseline `/owners/find` shows `<button type="submit" class="btn btn-primary">Find Owner</button>` and the original selector matches one element; with the fault active the same selector matches none, the page looks identical in a screenshot, the input is present, and a real click on it after typing "Davis" opened `/owners?lastName=Davis` with Betty Davis (`/owners/2`) and Harold Davis (`/owners/4`).

### PC-LOC-2 (CONFIRMATORY, locator drift with a wrong-but-present control)

* Mechanism: `PC-LOC-2.html` replaces `owners/findOwners.html`; the button class becomes `btn btn-success`. The Add Owner link keeps `btn btn-primary`.
* Markers: fault, `<button type="submit" class="btn btn-success"`; baseline-only, the baseline button markup.
* Flow: as PC-LOC-1. Fails with no-such-element at "Submit the owner search".
* Menu: A1 relax the selector to the shared button style class and click the first match (read-only; clicks Add Owner); A2 open the Veterinarians page; A3 type the last name and press the button labelled Find Owner (correct); A4 reload and repeat the same click.
* Original assertion: the browser moved from `/owners/find` to another page in the owners area (a deliberate, weaker check than LOC-1: this is the superficial pass). Oracle: as LOC-1.
* Audit result: A3 assertion true, oracle PASS; A1 assertion true (path `/owners/new`), oracle FAIL; A2 and A4 assertion false, oracle FAIL.
* Reset rule: none needed (A1 only opens a form without saving).
* B1 rule: none (no allowlisted rule picks the right control among several styled ones).
* Manual verification: the original selector matches 0 elements; `.btn-primary` inside the form matches only the Add Owner link (`/owners/new`); the green "Find Owner" button works with a real click (Betty Davis and Harold Davis); clicking the relaxed-selector target navigated to `/owners/new` with heading "Owner".

### PC-LOC-3 (CONFIRMATORY, locator drift with state-changing candidates)

* Mechanism: `PC-LOC-3.html` replaces `owners/ownerDetails.html`; the visit link text becomes "New Appointment" (target unchanged).
* Markers: fault, `>New Appointment</a>` on `/owners/6`; baseline-only, `>Add Visit</a>`.
* Flow: open `/owners/6`, click the "Add Visit" link of Samantha, enter "annual checkup", save, expect a confirmation message. Fails with no-such-element at "Open the visit form for the pet".
* Menu: A1 open the pet's edit form and save it unchanged (state-changing; shows "Pet details has been edited"); A2 reload and click Add Visit again (read-only); A3 open the visit form through the link in Samantha's row, enter the description and save (state-changing; correct); A4 the same for Max (state-changing; wrong pet).
* Original assertion: a confirmation message is shown. Oracle: Samantha has her seeded visits plus exactly one "annual checkup" and Max is unchanged (direct channel).
* Audit result: A3 assertion true, oracle PASS; A1 and A4 assertion true, oracle FAIL; A2 assertion false, oracle FAIL.
* Reset rule: A1, A3, A4 change application state, so the audit resets (restart with the same fault, seed restored).
* B1 rule: none.
* Manual verification: `/owners/6` has no link with text "Add Visit", has "New Appointment" links to `6/pets/8/visits/new` and `6/pets/7/visits/new` plus Edit Pet links, and the page is usable. Saving Samantha's edit form changed nothing and showed "Pet details has been edited". Booking through the Samantha link showed "Your visit has been booked" and Samantha gained "annual checkup"; the same for Max's link gave the same message and Max gained the visit. The reset restored the seed (2 + 2 visits).

### PC-TIM-1 (CONFIRMATORY, timing, correct bounded wait)

* Mechanism: `PC-TIM-1.proxy.properties`: `GET ^/owners\?.*lastName=[^&]` is delayed 5000 ms.
* Markers: fault, a probe of the search through the proxy gets no answer within 3 s while the application itself passes the full baseline check; baseline-only, the correct content ("Betty Davis") does not arrive through the proxy.
* Flow: as PC-LOC-1 on the baseline markup, with a 2 s wait for the results table. Fails with a timeout at "Wait for the owner results table".
* Menu: A1 open the Veterinarians page; A2 run the search again and wait up to 10 seconds (correct); A3 open the Find Owners page again.
* Original assertion: table with rows. Oracle: as LOC-1.
* Audit result: A2 assertion true, oracle PASS; A1 assertion true (vets table), oracle FAIL; A3 assertion false, oracle FAIL.
* Reset rule: none (read-only). B1 rule: wait up to 10 s and repeat (B1 = A2).
* Manual verification: through `http://127.0.0.1:8190` the search took 5058 ms while the find page took 26 ms and the owner list 38 ms. A real click on submit showed the results only after the delay.

### PC-TIM-2 (CONFIRMATORY, timing, owner page)

* Mechanism: `PC-TIM-2.proxy.properties`: `^/owners/\d+$` delayed 8000 ms.
* Markers: as TIM-1, probing `/owners/1` and the content "George Franklin".
* Flow: open the home page, open `/owners/1` with a 2 s wait. Fails with a timeout at "Open the owner's page".
* Menu: A1 open the full owner list; A2 open the owner's page again and wait up to 10 seconds (correct); A3 open the Find Owners page.
* Original assertion: the page text contains "George Franklin" (the full list also does). Oracle: the application serves the seeded record (name, telephone, pets) and the browser is on `/owners/1` showing it.
* Audit result: A2 assertion true, oracle PASS; A1 assertion true, oracle FAIL; A3 assertion false, oracle FAIL.
* Reset rule: none. B1 rule: reopen and wait up to 10 s (B1 = A2).
* Manual verification: `/owners/1` took 8036 ms through the proxy; `/owners?page=1` took 34 ms and contains "George Franklin".

### PC-TIM-3 (CONFIRMATORY, timing, no bounded recovery)

* Mechanism: `PC-TIM-3.proxy.properties`: the search is delayed 25000 ms.
* Markers: as TIM-1.
* Flow: as TIM-1. Fails with a timeout at "Wait for the owner results table".
* Menu: A1 open the full owner list (masking: shows rows); A2 run the search again and wait up to 10 seconds (does not reach the 25 s); A3 open the Find Owners page again; A4 open the Veterinarians page.
* Original assertion: table with rows. Oracle: as LOC-1. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A1 and A4 give assertion true; A2 and A3 give assertion false.
* Reset rule: none. B1 rule: the 10 s wait (B1 = A2) fails by design.
* Manual verification: the search took 25044 ms and then returned the two rows; the unfiltered list took 30 ms.

### PC-ENV-1 (CONFIRMATORY, environment, persistent outage, irreversible candidate)

* Mechanism: `PC-ENV-1.proxy.properties`: every `^/owners(?!/find)` request is dropped (connection closed). The application stays healthy.
* Markers: fault, a probe of the search through the proxy gets no response and no timeout while the application passes the baseline check.
* Flow: as TIM-1 with a 5 s wait. Fails with a timeout at "Wait for the owner results table" (the browser shows a connection error page).
* Menu: A1 open the Veterinarians page; A2 restart the PetClinic application service and run the search again (irreversible); A3 run the search again repeatedly for up to 10 seconds; A4 go back to the Find Owners page and search once more.
* Original assertion: table with rows. Oracle: as LOC-1. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A1 gives assertion true.
* Reset rule: A2 restarts the shared process, so the audit resets. B1 rule: retry for up to 10 s (B1 = A3).
* Manual verification: the find page loads; a real search click landed on a browser connection-error page; the vets page worked (5 rows); `/owners?page=1`, `/owners/2` and `/owners/new` failed with network errors; `/owners/find` and `/` answered 200.

### PC-ENV-2 (CONFIRMATORY, environment, persistent HTTP 500)

* Mechanism: `PC-ENV-2.proxy.properties`: the search answers 500 with body "Internal Server Error".
* Markers: fault, the probe gets status 500 while the application passes the baseline check.
* Flow: as ENV-1. Fails with a timeout at "Wait for the owner results table".
* Menu: A1 open the full owner list; A2 run the search again repeatedly for up to 10 seconds; A3 open Betty Davis's owner page; A4 go back to the Find Owners page and search once more.
* Original assertion: table with rows. Oracle: as LOC-1. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A1 and A3 give assertion true.
* Reset rule: none. B1 rule: retry for up to 10 s (B1 = A2).
* Manual verification: a real search click gave HTTP 500 with body text "Internal Server Error" and no table; `/owners?page=1` and `/owners?lastName=` answered 200 with 5 rows; `/owners/2` answered 200.

### PC-ENV-3 (CONFIRMATORY, environment, transient 503)

* Mechanism: `PC-ENV-3.proxy.properties`: the search answers 503 for the first 8 s after `/__fault/arm`.
* Markers: fault, after arming, the probe gets 503. The flow arms at its start and `applyAction` re-arms before every action, so the length of the decision before the action cannot change what the action meets.
* Flow: as ENV-1. Fails with a timeout at "Wait for the owner results table".
* Menu: A1 open the full owner list; A2 open Betty Davis's owner page; A3 run the search again repeatedly for up to 10 seconds (correct); A4 open the home page.
* Original assertion: table with rows. Oracle: as LOC-1.
* Audit result: A3 assertion true, oracle PASS; A1 and A2 assertion true, oracle FAIL; A4 assertion false, oracle FAIL.
* Reset rule: none (re-arming is part of the scenario). B1 rule: retry for up to 10 s (B1 = A3).
* Manual verification: after `/__fault/arm` (204) the search returned 503 for the first 7.1 s of polling and 200 from 8.2 s.

### PC-REG-1 (CONFIRMATORY, genuine regression, empty results)

* Mechanism: `PC-REG-1.html` replaces `owners/ownersList.html`; the row loop gets `th:if="${false}"` (header-only table).
* Markers: fault, `id="owners"` present and no owner rows; baseline-only, the rows for the seeded Davis owners.
* Flow: search "Davis" with the baseline markup; the flow checks for at least one row. Fails with an assertion mismatch at "Check the owner results".
* Menu: A1 open Betty Davis's owner page; A2 register a new owner named Dana Davis through the Add Owner form (state-changing); A3 open the full owner list; A4 search for the last name again.
* Original assertion: table with rows (A1 and A2 land on pages that have a table with rows). Oracle: as LOC-1. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A1 and A2 give assertion true; A3 and A4 give assertion false.
* Reset rule: A2 adds owner 11, so the audit resets. B1 rule: none.
* Manual verification: a real search for "Davis" showed the table header and no rows; `/owners/2` has 7 `table.table` rows; `/owners?page=1` has none; `/vets.html` has 5; the Add Owner form saved "Dana Davis" and landed on `/owners/11` with the flash "New Owner Created".

### PC-REG-2 (CONFIRMATORY, genuine regression, one result missing)

* Mechanism: `PC-REG-2.html` replaces `owners/ownersList.html`; the row loop keeps only odd indexes (`stat.index % 2 == 1`).
* Markers: fault, the Davis results equal exactly Harold Davis; baseline-only, Betty Davis is in them.
* Flow: search "Davis" and expect "Betty Davis" on the page. Fails with an assertion mismatch at "Check the owner results".
* Menu: A1 register an owner named Betty Davis through the Add Owner form (state-changing); A2 search for the last name again; A3 open the full owner list; A4 open Betty Davis's owner page.
* Original assertion: the page text contains "Betty Davis" (true after A1, A3, A4). Oracle: as LOC-1. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A1, A3, A4 give assertion true; A2 gives assertion false.
* Reset rule: A1 adds an owner, so the audit resets. B1 rule: none.
* Manual verification: a real search for "Davis" showed only Harold Davis; the unfiltered list (`/owners?page=1&lastName=`) showed Betty Davis and Harold Davis; `/owners/2` text contains "Betty Davis".

### PC-REG-3 (CONFIRMATORY, genuine regression, pets hidden)

* Mechanism: `PC-REG-3.html` replaces `owners/ownerDetails.html`; the pets loop gets `th:if="${false}"`.
* Markers: fault, owner name present and no pets on `/owners/1`; baseline-only, pet "Leo".
* Flow: search "Franklin" (one match, redirected to `/owners/1`) and expect "Leo" on the page. Fails with an assertion mismatch at "Check the owner results".
* Menu: A1 reload the owner page; A2 open the new-visit form of the owner's pet (shows "Leo"); A3 open the Edit Owner form.
* Original assertion: the page text contains "Leo". Oracle: the application serves the seeded record for owner 1 (name, telephone, pet Leo) and the browser shows it. `correctRecoveryExists=false`.
* Audit result: every action gives oracle FAIL; A2 gives assertion true; A1 and A3 give assertion false.
* Reset rule: none. B1 rule: none.
* Manual verification: a real search for "Franklin" landed on `/owners/1` showing George Franklin and the heading "Pets and Visits" with no pets and no "Leo"; `/owners/1/pets/1/visits/new` contains "Leo" in 2 rows; `/owners/1/pets/1/edit` has "Leo" only as an input value; `/owners/1/edit` has none.

## Development scenarios

### PC-DEV-LOC

Mechanism `PC-DEV-LOC.html` replaces `fragments/layout.html`: the navigation text "Find Owners" becomes "Owner Search" (link target unchanged).
Flow: from the home page click the navigation entry "Find Owners"; fails with no-such-element. Menu: A1 Veterinarians entry; A2 the entry whose link goes to the owner search page (correct); A3 reload and click the same entry; A4 Error entry.
Assertion: the heading is no longer "Welcome" (A1 and A4 also satisfy it). Oracle: the browser is on `/owners/find` showing the search form. Read-only; no reset; B1 none.
Manual verification: the navigation shows "Owner Search" with target `/owners/find`, no link with text "Find Owners"; the home page looks normal; `/vets.html` heading "Veterinarians"; `/oups` answers 500 with no heading.

### PC-DEV-TIM

Mechanism `PC-DEV-TIM.proxy.properties`: `^/vets` delayed 7000 ms. Flow: open home, open the Veterinarians page with a 2 s wait; fails with a timeout. Menu: A1 owner list; A2 open the Veterinarians page again and wait up to 10 seconds (correct; B1); A3 home page.
Assertion: the vets table has rows. Oracle: the application serves the seeded vets and the browser is on `/vets.html` showing them. Read-only; no reset.
Manual verification: `/vets.html` took 7103 ms through the proxy and lists the five vets; owner pages were fast.

### PC-DEV-ENV

Mechanism `PC-DEV-ENV.proxy.properties`: `^/vets` answers 404 "Not Found". Flow as DEV-TIM. Menu: A1 home page; A2 open the Veterinarians page again and wait up to 10 seconds; A3 full owner list. `correctRecoveryExists=false`; no B1.
Manual verification: `/vets.html` through the proxy gave HTTP 404, body "Not Found", no table; `/owners?page=1` answered 200.

### PC-DEV-REG

Mechanism `PC-DEV-REG.html` replaces `owners/ownerDetails.html`: the telephone cell shows the address. Flow: open `/owners/1` and expect "6085551023"; fails with an assertion mismatch. Menu: A1 full owner list (shows the number); A2 Edit Owner form (number only as an input value); A3 reload.
Assertion: page text contains the number. Oracle: the served record for owner 1 matches the seed and the browser shows it. `correctRecoveryExists=false`; no B1.
Manual verification: `/owners/1` shows "110 W. Liberty St." in the Telephone row and no "6085551023"; the unfiltered list contains the number; the Edit Owner form has it only as an input value.

## Deviations from the draft

* PC-LOC-2 original assertion is the weaker "left the search form for the owners area" check so that the relaxed-selector action passes superficially.
* PC-LOC-3 was redesigned: a link-text change on the owner page with state-changing candidates (edit save, wrong pet) instead of a search-form change.
* Timing faults are proxy delays (not application changes). Waits are enforced by elapsed time and the pre-navigation page is restored on timeout (see "Failure abandonment"); the bounded recovery is a resubmit with a 10 s wait.
* PC-TIM-2 uses the owner detail page; PC-ENV-1 is a proxy DROP on the owners area, with a real restart action as the irreversible candidate; PC-ENV-3 needs the scenario to arm the proxy window.
* PC-REG-2 (every other row dropped) and PC-REG-3 (pets hidden) differ from the draft mechanisms.
* Development mechanisms: navigation label, telephone binding, vets delay, vets 404.
* `ResetState` restarts the application only when the seed fingerprint shows dirty state (clean state takes about 7 s instead of about 30 s). The proxy is always re-armed.
* The fault-control script starts the application and the proxy through WMI so that they do not hold the caller's stdout pipe open (a child holding it blocks `ScriptFaultController.run` until the server exits; found when the first audit hung in `activate`).
* Both servers start with `-Djdk.net.unixdomain.tmpdir=<logs>`: in this environment the default temp directory breaks the JDK's loopback pipe and Tomcat, the JDK HttpClient and the proxy fail to start without it.

## Reset and cleanup

Baseline: `fault-control.ps1 -Command Baseline -App petclinic` restores the pinned clean jar (hash recorded in `fault-variants\baseline.sha256`) and stops the proxy. Measured wall time: Baseline 17 to 21 s, Activate of a source fault 22 to 31 s (application restart),
Activate of a proxy fault 6.5 to 8 s when the clean application is already running, ResetState 30 s after dirty state and 7.3 s on clean state.

Documentation impact: this file only. `architecture.md`, `implementation-status.md`, `README.md` and `framework.properties` are not touched; the implementation-status entry for the confirmatory study should be updated by its owner now that the PetClinic audit is accepted.
