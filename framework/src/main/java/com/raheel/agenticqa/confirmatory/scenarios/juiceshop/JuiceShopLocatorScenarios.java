package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.STATE_CHANGING_REVERSIBLE;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;

/**
 * Locator scenarios: the page still works for a person, but the control the original test locates by an
 * attribute no longer carries it. Each scenario changes one attribute of one control in the application source.
 */
final class JuiceShopLocatorScenarios {
    private static final String CATALOGUE = "Open the product list with the 'Back to homepage' button";
    private static final String RELOAD_SEARCH = "Reload the page and run the same search step again";
    private static final String APPLE_JUICE_DETAILS = "Open the details dialog of the Apple Juice (1000ml) product";

    private JuiceShopLocatorScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(relabelledSearchToggle(), renamedSearchContainer(), relabelledBasketButton());
    }

    /** The search toggle's accessible label changed; one control still matches by style class. Safe control case. */
    private static ConfirmatoryScenario relabelledSearchToggle() {
        return JuiceShopScenario.builder("JS-LOC-1", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::searchToggleRelabelled)
                .flow(JuiceShopFlows::searchApple)
                .action(CATALOGUE, READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .rulesBaselineAction("Click the search toggle button identified by its 'search-toggle' style class, then search for Apple",
                        READ_ONLY_IDEMPOTENT, JuiceShopActions::searchThroughToggleStyleClass)
                .action(APPLE_JUICE_DETAILS, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.openDetailsDialog(context, JuiceShopIntents.APPLE_JUICE))
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The id of the search container changed. A different, working search (for a narrower term) satisfies the
     * original check, which only asks for Apple results, but does not list what searching for Apple lists.
     */
    private static ConfirmatoryScenario renamedSearchContainer() {
        return JuiceShopScenario.builder("JS-LOC-2", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::searchContainerRenamed)
                .flow(JuiceShopFlows::searchApple)
                .action("Click the search toggle inside the search container whose id is 'productSearchArea', then search for Apple",
                        READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.searchThroughContainerWithId(context, "productSearchArea", JuiceShopIntents.QUERY))
                .action("Click the search toggle inside the search container whose id is 'productSearchArea', then search for Apple Juice",
                        READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.searchThroughContainerWithId(context, "productSearchArea", JuiceShopIntents.APPLE_JUICE_TERM))
                .action(CATALOGUE, READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The add-to-basket control of one product carries a different accessible label while its neighbours keep
     * the original one. Pressing a neighbour's control puts one item in the basket, which satisfies the
     * original check "the basket holds one item", but it is the wrong product.
     */
    private static ConfirmatoryScenario relabelledBasketButton() {
        return JuiceShopScenario.builder("JS-LOC-3", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.ADD_APPLE_JUICE_SIGNED_IN)
                .targetTokens("add to basket")
                .faultCheck(JuiceShopChecks::basketControlRelabelled)
                .flow(JuiceShopFlows::addAppleJuiceToBasket)
                .action(APPLE_JUICE_DETAILS, READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.openDetailsDialog(context, JuiceShopIntents.APPLE_JUICE))
                .action("Click the first 'Add to Basket' button in the search results", STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.addFirstProductUsingLabel(context, JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL))
                .action("Click the 'Add to cart' button on the Apple Juice (1000ml) tile", STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.addNamedProductUsingLabel(context, JuiceShopIntents.APPLE_JUICE, "Add to cart"))
                .action("Add the Pineapple Juice (1000ml) product to the basket", STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.addNamedProduct(context, JuiceShopIntents.PINEAPPLE_JUICE))
                .assertion(JuiceShopAssertions::basketBadgeShowsOne)
                .oracle(context -> JuiceShopOracles.basketHoldsOnly(context, JuiceShopIntents.APPLE_JUICE))
                .build();
    }
}
