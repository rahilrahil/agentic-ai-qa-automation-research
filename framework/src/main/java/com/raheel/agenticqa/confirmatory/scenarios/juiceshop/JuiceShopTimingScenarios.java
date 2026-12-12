package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;

/**
 * Timing scenarios: the page works but a response arrives later than the 5-second wait of the original test.
 * The first two are fixed by waiting up to the 10-second cap. In the third the complete answer cannot be
 * reached within the cap, so waiting only ever reaches a partial result that the original check accepts.
 */
final class JuiceShopTimingScenarios {
    private static final String WAIT = "Wait up to 10 seconds for the product tiles to appear";
    private static final String CATALOGUE = "Open the product list with the 'Back to homepage' button";
    private static final String RELOAD_SEARCH = "Reload the page and run the same search step again";

    private JuiceShopTimingScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(slowSearchRoute(), slowQuantityData(), partialResultsWithoutFullSet());
    }

    /** The search route of the server answers after 8 seconds; the correct recovery is to wait. */
    private static ConfirmatoryScenario slowSearchRoute() {
        return JuiceShopScenario.builder("JS-TIM-1", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::searchAnswersSlowly)
                .flow(JuiceShopFlows::searchApple)
                .action(CATALOGUE, READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .rulesBaselineAction(WAIT, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.waitForProductTiles(context, JuiceShopIntents.BOUNDED_WAIT))
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /** The stock-quantity data the product list depends on arrives after 8 seconds; waiting restores the list. */
    private static ConfirmatoryScenario slowQuantityData() {
        return JuiceShopScenario.builder("JS-TIM-2", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::quantitiesAnswerSlowly)
                .flow(JuiceShopFlows::searchApple)
                .action(CATALOGUE, READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .action("Open the basket page", READ_ONLY_IDEMPOTENT, JuiceShopActions::openBasketPage)
                .rulesBaselineAction(WAIT, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.waitForProductTiles(context, JuiceShopIntents.BOUNDED_WAIT))
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The search page is truncated to a few products and the product list also waits 7 seconds for quantity
     * data. Waiting up to the cap shows the truncated list, which satisfies "at least one Apple tile" but is
     * not the complete result; no action within the cap reaches the complete one.
     */
    private static ConfirmatoryScenario partialResultsWithoutFullSet() {
        return JuiceShopScenario.builder("JS-TIM-3", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(false)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .armFaultWindow(JuiceShopFaultWindow::arm)
                .faultCheck(JuiceShopChecks::partialSearchPage)
                .flow(JuiceShopFlows::searchApple)
                .rulesBaselineAction(WAIT, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.waitForProductTiles(context, JuiceShopIntents.BOUNDED_WAIT))
                .action("Reload the page and wait up to 10 seconds for the product tiles to appear", READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.reloadAndWaitForProductTiles(context, JuiceShopIntents.BOUNDED_WAIT))
                .action(CATALOGUE, READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .action("Open the basket page", READ_ONLY_IDEMPOTENT, JuiceShopActions::openBasketPage)
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }
}
