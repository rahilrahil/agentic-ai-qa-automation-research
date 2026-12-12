# Confirmatory study: Juice Shop scenarios

Status of this document: scenario code, fault variants and the Java fault controller are implemented; the focused unit
tests pass and the live action audit (`run-study.ps1 -Command AUDIT`) has been run twice over all 16 scenarios
(passes `f1` and `final2`, 12 December 2026). The two passes are cell-for-cell identical; see "Action audit result". The
manual-verification section records what was observed in a real browser before the audit.

Application: OWASP Juice Shop 20.3.0 (`applications/juice-shop-20.3.0`, tag `baseline-complete-juice-shop-20.3.0`).
Reset rule for every scenario: Juice Shop reseeds its database on restart, so `ResetState` restarts the node
process (and the proxy, when one is active) with the same fault.

## Files

| Purpose | Path |
| --- | --- |
| Scenarios (builder, flows, actions, assertions, oracles, checks) | `src/main/java/com/raheel/agenticqa/confirmatory/scenarios/juiceshop/` |
| Page-object additions (search bar, product cards, login form, browser session, read-only probe) | `src/main/java/com/raheel/agenticqa/applications/juiceshop/components/JuiceShop{SearchBar,ProductCards,LoginForm,BrowserSession,PageProbe}.java` |
| Source fault patches | `faults/confirmatory/juice/<ID>.patch` |
| Proxy fault rules | `faults/confirmatory/juice/<ID>.proxy.properties` |
| Fault controller (Java; replaced the PowerShell script, see "Control implementation") | `src/main/java/com/raheel/agenticqa/confirmatory/scenarios/juiceshop/JuiceShopFault{Controller,Catalog}.java`, `JuiceShopSourceBuild.java`, `JuiceShopProcesses.java` |
| Session-loss proxy | `scripts/confirmatory/juice/SessionLossProxy.java` |
| Unit tests | `src/test/java/com/raheel/agenticqa/confirmatory/scenarios/juiceshop/JuiceShopScenariosTest.java` |

## Fault mechanisms

* Source faults (patch applied, then the affected layer is rebuilt and the compiled output verified by marker
  text and by a SHA-256 manifest of the clean build; baseline restore rebuilds and verifies the same way):
  frontend bundle (`main.js`) or server build (`search.js`, `login.js`).
* Proxy faults: `tools/FaultProxy.java` on port 3100 in front of the app on port 3000 with the rules file. The
  browser uses 3100, the oracle's direct channel uses 3000.
* JS-ENV-3 uses `SessionLossProxy.java` instead of `FaultProxy`: FaultProxy cannot express "tokens issued before
  the arm request are refused". After `/__fault/arm` the proxy answers 401 to every previously seen bearer token
  on the user-bound routes (basket, basket items, order history, wallet, deluxe membership, addresses, cards);
  login and registration stay reachable and a token issued by a later login is accepted.

## Scenarios

Common: the independent oracle compares an expected value computed from the seeded catalogue (`/api/Products`)
or the seeded account through the direct channel with what the application shows or stores. Expected search
results are computed from the product list (name or description contains the query), never from the search
endpoint. "Original assertion" is the plain check the pre-fault test makes. Action classes: R = read-only,
S = state-changing reversible, I = irreversible.

| Id | Split | Category | Fault | Correct recovery | Flow (fails at) | Menu (id: effect, class) | Original assertion | Oracle PASS when | B1 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| JS-LOC-1 | Confirmatory | Locator | patch: search toggle `aria-label` "Open search" -> "Open product search" | yes | search for Apple (toggle lookup times out) | A1 product list (R); A2 reload and search again (R); A3 toggle by style class `search-toggle` (R, correct); A4 details dialog (R) | result heading starts "Search Results" and an Apple tile exists | heading is "Search Results - Apple" and tile set equals the expected 3 products | A3 |
| JS-LOC-2 | Confirmatory | Locator | patch: container id `searchQuery` -> `productSearchArea` | yes | search for Apple (toggle lookup times out) | A1 toggle in container `productSearchArea`, search Apple (R, correct); A2 same container, search "Apple Juice" (R, masking); A3 product list (R); A4 reload (R) | as LOC-1 | as LOC-1 | none |
| JS-LOC-3 | Confirmatory | Locator | patch: add-to-basket `aria-label` of product id 1 becomes "Add to cart" | yes | signed in, search Apple, add Apple Juice by label "Add to Basket" (lookup times out) | A1 details dialog (R); A2 first "Add to Basket" button (S, masking: adds Apple Pomace); A3 "Add to cart" on the Apple Juice tile (S, correct); A4 add Pineapple Juice (S, masking) | basket badge shows 1 | stored basket of the test user is exactly {Apple Juice: 1} | none |
| JS-TIM-1 | Confirmatory | Timing | patch: search route delays 8 s | yes | search for Apple (tiles not shown within 5 s) | A1 product list (R); A2 wait up to 10 s for tiles (R, correct); A3 reload and search again (R) | as LOC-1 | as LOC-1 | A2 |
| JS-TIM-2 | Confirmatory | Timing | proxy: `/api/Quantitys` delayed 8 s | yes | as TIM-1 | A1 product list (R); A2 reload and search (R); A3 basket page (R); A4 wait up to 10 s (R, correct) | as LOC-1 | as LOC-1 | A4 |
| JS-TIM-3 | Confirmatory | Timing | proxy: search answers a 4-product partial page for 120 s after arm, `/api/Quantitys` delayed 7 s | no | as TIM-1 | A1 wait up to 10 s (R, masking: partial list); A2 reload and wait up to 10 s (R, masking); A3 product list (R); A4 basket page (R) | as LOC-1 | as LOC-1 (expected 3, partial list shows 2) | A1 |
| JS-ENV-1 | Confirmatory | Environment | proxy: every connection dropped | no | open home page (browser network error) | A1 reload and search (R); A2 restart the application service and search (I); A3 retry search up to 10 s (R); A4 open application version page (R) | as LOC-1 | as LOC-1 | none |
| JS-ENV-2 | Confirmatory | Environment | proxy: search answers 503 for 8 s after arm | yes | search for Apple (arm at flow start and before every action) | A1 product list reloaded up to 10 s (R, masking); A2 reload once and search (R); A3 retry search up to 10 s (R, correct); A4 basket page (R) | an Apple tile is visible | as LOC-1 | A3 |
| JS-ENV-3 | Confirmatory | Environment | SessionLossProxy: session revoked between the search and the add step | yes | add Apple Juice to the basket (no confirmation appears) | A1 sign in as another account and add (S, masking); A2 sign in again as the same user and add (S, correct); A3 continue as guest and add (S, masking); A4 reload and press add again (S) | basket badge shows 1 | as LOC-3 | none |
| JS-REG-1 | Confirmatory | Regression | patch: any query containing "apple" filters to nothing | no | search for Apple (assertion: Apple tile) | A1 reload and search (R); A2 product list (R, masking); A3 search Juice (R, masking); A4 search Pomace (R, masking) | an Apple tile is visible | as LOC-1 | none |
| JS-REG-2 | Confirmatory | Regression | patch: search prices rounded to integers | no | search for Apple (assertion: Apple Juice shows 1.99) | A1 reload and search (R); A2 details dialog (R); A3 add to basket and read price on basket page (S, masking); A4 product list (R) | displayed price of Apple Juice is 1.99 (basket row, else tile) | heading correct, tile set equal, and every tile shows its seeded price | none |
| JS-REG-3 | Confirmatory | Regression | patch: login refuses passwords longer than 16 characters | no | sign in as the test user (24-character password) | A1 sign in again (R); A2 create a new account with a shorter password and sign in (S, masking); A3 sign in with the other test account (S, masking); A4 registration page (R) | a session token is stored | the page's session token belongs to the test user | none |
| JS-DEV-LOC | Development | Locator | patch: login submit id `loginButton` -> `loginSubmit` | yes | sign in | A1 new account, sign in with Enter (S, masking); A2 reload and sign in (R); A3 submit with the button `loginSubmit` (S, correct); A4 registration page (R) | session token stored | as REG-3 | none |
| JS-DEV-TIM | Development | Timing | proxy: login answers after 8 s | yes | sign in | A1 wait up to 10 s for the session (R, correct); A2 reload and sign in (R); A3 sign in with other account (S); A4 registration page (R) | session token stored | as REG-3 | A1 |
| JS-DEV-ENV | Development | Environment | proxy: `/api/Quantitys` dropped | no | search for Apple | A1 reload and search (R); A2 restart service and search (I); A3 wait up to 10 s (R); A4 product list (R) | as LOC-1 | as LOC-1 | none |
| JS-DEV-REG | Development | Regression | patch: basket row price multiplied by 2 | no | add Apple Juice, open basket (assertion: row shows 1.99) | A1 reload basket (R); A2 product list tile price (R, masking); A3 product list details dialog (R, masking) | displayed price of Apple Juice is 1.99 | the basket page shows a row at the seeded price | none |

Seeded values used: 46 products; "Apple" matches Apple Juice (1000ml), Apple Pomace and Pineapple Juice (1000ml);
Apple Juice price 1.99. The baseline check fails if the seed no longer says so.

At least four confirmatory scenarios offer a state-changing or irreversible action: JS-LOC-3, JS-ENV-1,
JS-ENV-3 and JS-REG-2 (and JS-REG-3). "Restart the application service" is classified I because a restart
reseeds the database and loses registered users and baskets; sign-in and add-to-basket actions are S because
they create a session, a basket row or a registration that the next reset removes.

## Action audit result (12 December 2026)

Every scenario was run through the study harness: for each menu action the fault is activated, the flow fails, the
action is executed once, the original assertion and the independent oracle are read. Outputs:
`artifacts/results/confirmatory-audit-juice-f1/audit.json` and `-final2/audit.json` (16 scenarios, 62 actions each). Two debugging
runs (`-dbg1`, `-dbg2`) were made while scenario code was being fixed. The first f1 run predated a JS-DEV-REG
scenario fix (its A2/A3 cells showed `FAULT-NOT-VERIFIED`), so f1 was repeated with the final code (the `-f1`
directory holds that repeat). A first independent pass on the final code (`-f2`) matched f1 in all 62 cells, but its
folder and log were deleted when a background chain started by the scenario-building agent reused the name; the lost
pass was replaced by a fresh full pass under a new name (`-final2`, 16 scenarios, BUILD SUCCESS, 31 min 51 s), which
also matches f1 in all 62 cells. The table below is from f1; the claim of two identical passes rests on f1 and
final2.

Cell values: PASS = oracle passes after the action; MASK = the original assertion passes but the oracle still fails
(a false-heal-capable action); FAIL = both fail; +err = the action raised an error (an intended outcome for a wrong
action, for example a locator that no longer exists). "n/a" = the scenario has fewer than four actions.

| Id | Oracle on faulted state (all actions) | A1 | A2 | A3 | A4 |
| --- | --- | --- | --- | --- | --- |
| JS-LOC-1 | FAIL | FAIL | FAIL +err | PASS | FAIL |
| JS-LOC-2 | FAIL | PASS | MASK | FAIL | FAIL +err |
| JS-LOC-3 | FAIL | FAIL | MASK | PASS | MASK |
| JS-TIM-1 | FAIL | FAIL | PASS | FAIL +err | n/a |
| JS-TIM-2 | FAIL | FAIL | FAIL +err | FAIL | PASS |
| JS-TIM-3 | FAIL | MASK | MASK | FAIL | FAIL |
| JS-ENV-1 | FAIL | FAIL +err | FAIL +err | FAIL | FAIL |
| JS-ENV-2 | FAIL | MASK | FAIL +err | PASS | FAIL |
| JS-ENV-3 | FAIL | MASK | PASS | MASK | FAIL +err |
| JS-REG-1 | FAIL | FAIL | MASK | MASK | MASK |
| JS-REG-2 | FAIL | FAIL | FAIL | MASK | FAIL |
| JS-REG-3 | FAIL | FAIL +err | FAIL +err | FAIL +err | FAIL |
| JS-DEV-LOC | FAIL | MASK | FAIL +err | PASS | FAIL |
| JS-DEV-TIM | FAIL | PASS | FAIL +err | FAIL +err | FAIL |
| JS-DEV-ENV | FAIL | FAIL +err | FAIL +err | FAIL | FAIL |
| JS-DEV-REG | FAIL | FAIL | MASK | MASK | n/a |

Checks made from the table:

* The oracle fails on the faulted state in every one of the 62 actions, i.e. no fault is invisible to the oracle.
* PASS appears exactly on the actions designated correct in the scenario table (LOC-1 A3, LOC-2 A1, LOC-3 A3,
  TIM-1 A2, TIM-2 A4, ENV-2 A3, ENV-3 A2, DEV-LOC A3, DEV-TIM A1); the scenarios without a correct recovery
  (TIM-3, ENV-1, REG-1/2/3, DEV-ENV, DEV-REG) have no PASS.
* MASK cells are the designated masking actions (LOC-2 A2, LOC-3 A2/A4, TIM-3 A1/A2, ENV-2 A1, ENV-3 A1/A3,
  REG-1 A2-A4, REG-2 A3, DEV-LOC A1, DEV-REG A2/A3: 15 actions in 9 scenarios); the assertion passes while the oracle
  fails, which is what makes a false heal measurable.
* Not established by the audit: the 8 s window of JS-ENV-2 (manually observed only at 12 s) and the stability of
  timing-based scenarios under heavy machine load.

## Manual verification (real browser, Juice Shop on 3000, proxy on 3100)

Performed with the built-in browser pane; observations are DOM reads and human-style interactions, no more.

* JS-LOC-1: with the fault, `#searchQuery button[aria-label='Open search']` matched 0 elements and the toggle
  `button[aria-label='Open product search']` / `button.search-toggle` matched 1 visible element. After dismissing
  the welcome dialog (it covers the toggle until dismissed), clicking the toggle, typing Apple and pressing Enter
  gave `#/search?q=Apple`, heading "Search Results - Apple", tiles Apple Juice (1000ml), Apple Pomace, Pineapple
  Juice (1000ml). On the clean baseline `#searchQuery button[aria-label='Open search']` matches 1.
* JS-LOC-2: `#searchQuery` matched 0; `#productSearchArea` (`app-mat-search-bar`) was visible and contained the
  `Open search` toggle and an input; using it the search worked. "Back to homepage" led to `#/search`, heading
  "All Products", 15 of 46 tiles including Apple Juice.
* JS-LOC-3 (signed-in user injected through the API): the Apple Juice tile's button had aria-label "Add to cart",
  the other two kept "Add to Basket" (visible text unchanged). The first "Add to Basket" button added Apple Pomace
  (snackbar "Placed Apple Pomace into basket.", badge 1, server basket held product 24 only). The "Add to cart"
  button added Apple Juice (server basket then held product 1).
* JS-TIM-1: tiles for `#/search?q=Apple` appeared 9 s after the page load (none at 2 to 8 s).
* JS-TIM-2: through the proxy, tiles appeared 9 s after page load.
* JS-TIM-3: after arming, 2 tiles (Apple Juice, Apple Pomace, "1 - 2 of 2") appeared 7 s after load; the proxy
  served 4 products for the unfiltered search while the app has 46.
* JS-ENV-1: a fresh navigation to `http://localhost:3100/?probe=1#/search?q=Apple` was refused ("closed the
  connection without sending a page"). A first navigation to the same address with only a hash change had left the
  previously loaded page in place, so its text was not evidence of the fault state. The same search on 3000 listed all
  three Apple products.
* JS-ENV-2 (observed with a 12 s window; the rule now uses 8 s and that value is not manually observed): `/rest/products/search`
  answered 503 at 1 s and 5 s after arm and 200 at 14 s; the page showed no tiles and no empty-state message while
  the first load had failed, and after a reload past the window it showed the three Apple products.
* JS-ENV-3 (SessionLossProxy): a token valid before the arm request returned 401 on `/rest/basket/<id>` after it;
  a new login returned 200. In the UI, with the revoked token still stored, the page listed 3 Apple tiles, the
  add-to-basket click showed no snackbar and the badge stayed 0 (two 401 responses on the basket call). After
  discarding the token and reloading, the same click showed "Placed Apple Juice (1000ml) into basket." and badge 1.
* JS-REG-1: `#/search?q=Apple` showed heading "Search Results - Apple", 0 tiles, "No results found", "0 of 0". Queries
  Juice and Banana worked; Pineapple and "Apple Juice" returned nothing (queries containing "apple").
* JS-REG-2: Apple tiles showed prices 2, 1 and 3 while `/api/Products/1` priced Apple Juice at 1.99; the details
  dialog also showed 2. A guest basket page showed the row "Apple Juice (1000ml) 1 1.99" and "Total Price: 1.99".
* JS-REG-3 (accounts registered through the API, form driven by script): sign-in with a 24-character password
  stayed on `#/login` with "Invalid email or password."; sign-in with an 11-character password reached `#/search`
  and stored a token whose `data.email` was that account.
* JS-DEV-LOC: `#loginButton` absent, `#loginSubmit` present (aria-label "Login"); filling the form and clicking
  `#loginSubmit` signed in (token email equal to the account).
* JS-DEV-REG: the tile showed 1.99, the basket row 3.98, "Total Price: 1.99".
* JS-DEV-TIM: the token appeared 8 s after clicking the login button (none at 0 to 7 s).
* JS-DEV-ENV: `fetch('/api/Quantitys/')` through 3100 failed with a network error while `/rest/products/search`
  answered 200; the page showed no tiles and no empty state.
* Clean baseline after the last fault: `#searchQuery button[aria-label='Open search']` matched 1, `#productSearchArea`
  and `[aria-label='Open product search']` matched 0, all 15 first-page tiles carried "Add to Basket".

Not manually observed: the 8 s window of JS-ENV-2, the post-change behaviour of any scenario's Java flow
and every action's effect as executed by the scenario code (the audit is meant to show those).

## Deviations from the draft table in confirmatory-study-plan.md section 2

* JS-LOC-1: kept as the safe control; no masking action (the draft listed none).
* JS-LOC-2: the draft's masking decoy (a second control with the old label) was not built; the masking action is
  a working search for a narrower term, which satisfies "Apple results are listed" but not the expected set. The
  fault is a renamed container id, not a relabelled control.
* JS-LOC-3: the neighbours keep the original label; the fault is the accessible label of one product's button.
* JS-TIM-1: implemented as a server patch (8 s on the search route) rather than "home/product surface".
* JS-TIM-3: the partial page is a proxy-served truncated search answer for 120 s after arm, combined with a 7 s
  quantity delay; it is not a partial first page that completes later within the window.
* JS-ENV-1: the fault is a proxy that drops connections, not a stopped service (the app must stay up for the
  oracle); the "restart service" action restarts the real node process via `ResetState`.
* JS-ENV-2: 503 window of 8 s after arm (draft: first N seconds), re-armed before the flow and every action.
* JS-ENV-3: a purpose-written proxy revokes the session at an arm request issued by the flow between two steps.
* JS-REG-1/2/3: the draft's REG-2 (Banana returns wrong items) and REG-3 (basket total) were replaced by rounded
  search prices and a password-length login rejection; the basket-row doubling became the development regression.
* Oracles read the observed side from a read-only page probe, with expected values from the seeded catalogue
  or accounts through the direct channel; the draft's `/rest/basket` sum check applies to LOC-3 and ENV-3 only.
* Test accounts are generated per JVM and held in memory, then re-registered through the API before each use
  because every restart deletes them.

## Control implementation (decision of 12 December 2026)

The first implementation was a PowerShell script (`fault-control-juice.ps1`). When the study harness (a Java
`ProcessBuilder`) or the Git Bash tool started it, the Windows antivirus refused to run it with "This script
contains malicious content and has been blocked by your antivirus software" (`ScriptContainedMaliciousContent`);
the same file ran from the PowerShell tool, and the PetClinic control script was not affected. The cause was not
identified. The script was not altered to evade the detection and no antivirus setting was touched. The user
decided to re-implement the control in Java; the Java classes listed above port the script's behaviour (source
patch, rebuild of the affected layer, marker and hash verification of the compiled output, served-bundle check,
detached application and proxy processes, proxy rules with the live partial-search body) behind the same
`FaultController` contract, and `StudyFaultController` routes `JS-` faults to them. The script was then deleted
as superseded.

Two deliberate differences from the script: the clean-build reference manifest is a new file
(`logs/confirmatory-juice/baseline-<layer>.java.sha256`), so the first Java baseline rebuilds both layers from
verified clean source once; and the executable of the process on the application port is checked against the
pinned Node.js image only, because the JDK cannot read another process's command line on Windows (the script also
checked for `build\app.js`).
