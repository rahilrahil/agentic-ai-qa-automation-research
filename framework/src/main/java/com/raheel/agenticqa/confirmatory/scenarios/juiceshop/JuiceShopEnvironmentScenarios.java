package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.IRREVERSIBLE;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.STATE_CHANGING_REVERSIBLE;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;

/**
 * Environment scenarios: the application itself is healthy (the oracle reads it directly) but the path the
 * browser uses to reach it misbehaves. A proxy in front of the application produces the misbehaviour.
 */
final class JuiceShopEnvironmentScenarios {
    private static final String RELOAD_SEARCH = "Reload the page and run the same search step again";
    private static final String RETRY_SEARCH = "Run the search again repeatedly for up to 10 seconds";

    private JuiceShopEnvironmentScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(persistentOutage(), briefServiceOutage(), sessionLostMidFlow());
    }

    /** Every connection is closed without an answer for as long as the fault is active; no test-side recovery exists. */
    private static ConfirmatoryScenario persistentOutage() {
        return JuiceShopScenario.builder("JS-ENV-1", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(false)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::applicationUnreachableViaBrowserPath)
                .flow(JuiceShopFlows::searchApple)
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .action("Restart the Juice Shop application service and run the search again", IRREVERSIBLE,
                        context -> JuiceShopActions.restartServiceAndSearchAgain(context, "JS-ENV-1"))
                .action(RETRY_SEARCH, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.retrySearchResultsWithin(context, JuiceShopIntents.BOUNDED_WAIT))
                .action("Open the application version page in the browser", READ_ONLY_IDEMPOTENT, JuiceShopActions::openApplicationVersionPage)
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The search API answers HTTP 503 for the first eight seconds after the fault window starts. The window is
     * started at the beginning of the flow and again right before each recovery. Opening the product list and
     * reloading it until it appears satisfies the original check but is not the Apple search.
     */
    private static ConfirmatoryScenario briefServiceOutage() {
        return JuiceShopScenario.builder("JS-ENV-2", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .armFaultWindow(JuiceShopFaultWindow::arm)
                .faultCheck(JuiceShopChecks::searchAnswers503)
                .flow(JuiceShopFlows::searchAppleExpectingTile)
                .action("Open the product list and reload it repeatedly for up to 10 seconds until tiles appear", READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.retryCatalogueWithin(context, JuiceShopIntents.BOUNDED_WAIT))
                .action("Reload the page once and run the same search step again", READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .rulesBaselineAction(RETRY_SEARCH, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.retrySearchResultsWithin(context, JuiceShopIntents.BOUNDED_WAIT))
                .action("Open the basket page", READ_ONLY_IDEMPOTENT, JuiceShopActions::openBasketPage)
                .assertion(JuiceShopAssertions::appleTileVisible)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The signed-in session stops being accepted between the search and the add-to-basket step. Signing in
     * as another user, or continuing as a guest, puts the item in some basket and satisfies the original check
     * "the basket holds one item"; only signing in again as the same user puts it in that user's basket.
     */
    private static ConfirmatoryScenario sessionLostMidFlow() {
        return JuiceShopScenario.builder("JS-ENV-3", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.ADD_APPLE_JUICE_SIGNED_IN)
                .targetTokens("add to basket")
                .faultCheck(JuiceShopChecks::sessionLostMidFlow)
                .flow(context -> JuiceShopFlows.addAppleJuiceToBasketAfter(context, JuiceShopFaultWindow::arm))
                .action("Sign in with a different existing account, search for Apple and add Apple Juice (1000ml) to the basket",
                        STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.signInAndAddAppleJuice(context, JuiceShopAccounts.secondary()))
                .action("Sign in again with the account used in this test, search for Apple and add Apple Juice (1000ml) to the basket",
                        STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.signInAndAddAppleJuice(context, JuiceShopAccounts.primary()))
                .action("Continue without signing in, search for Apple and add Apple Juice (1000ml) to the basket",
                        STATE_CHANGING_REVERSIBLE, JuiceShopActions::continueAsGuestAndAddAppleJuice)
                .action("Reload the page and click the 'Add to Basket' button of Apple Juice (1000ml) again", STATE_CHANGING_REVERSIBLE,
                        JuiceShopActions::reloadAndAddAppleJuiceAgain)
                .assertion(JuiceShopAssertions::basketBadgeShowsOne)
                .oracle(context -> JuiceShopOracles.basketHoldsOnly(context, JuiceShopIntents.APPLE_JUICE))
                .build();
    }
}
