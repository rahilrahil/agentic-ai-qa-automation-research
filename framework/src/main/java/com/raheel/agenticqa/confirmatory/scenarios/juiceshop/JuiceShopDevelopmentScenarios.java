package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.IRREVERSIBLE;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.STATE_CHANGING_REVERSIBLE;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;

/**
 * Development scenarios, one per category, each built on a different mechanism and a different part of the
 * shop than any confirmatory scenario so that tuning on them does not leak into the held-out set.
 */
final class JuiceShopDevelopmentScenarios {
    private static final String RELOAD_SEARCH = "Reload the page and run the same search step again";
    private static final String RELOAD_SIGN_IN = "Reload the page and run the same sign-in step again";
    private static final String REGISTRATION = "Open the registration page";

    private JuiceShopDevelopmentScenarios() { }

    static List<ConfirmatoryScenario> development() {
        return List.of(renamedLoginButton(), slowSignIn(), quantityDataOutage(), doubledBasketRowPrice());
    }

    /** The id of the login submit button changed; the form still submits with the Enter key. */
    private static ConfirmatoryScenario renamedLoginButton() {
        return JuiceShopScenario.builder("JS-DEV-LOC", Split.DEVELOPMENT, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SIGN_IN)
                .targetTokens("login")
                .faultCheck(JuiceShopChecks::loginControlRenamed)
                .flow(JuiceShopFlows::signIn)
                .action("Create a new account with a shorter password and sign in with it by pressing Enter in the form",
                        STATE_CHANGING_REVERSIBLE, JuiceShopActions::registerNewAccountAndSignInWithEnterKey)
                .action(RELOAD_SIGN_IN, READ_ONLY_IDEMPOTENT, JuiceShopActions::signInAgainThroughOriginalControl)
                .action("Sign in as the test user with the login button whose id is 'loginSubmit'", STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.signInThroughControlWithId(context, JuiceShopAccounts.primary(), "loginSubmit"))
                .action(REGISTRATION, READ_ONLY_IDEMPOTENT, JuiceShopActions::openRegistrationPage)
                .assertion(JuiceShopAssertions::sessionTokenStored)
                .oracle(JuiceShopOracles::signedInAsTestUser)
                .build();
    }

    /** The sign-in answer arrives after 8 seconds; waiting for the session restores the sign-in. */
    private static ConfirmatoryScenario slowSignIn() {
        return JuiceShopScenario.builder("JS-DEV-TIM", Split.DEVELOPMENT, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(JuiceShopIntents.SIGN_IN)
                .targetTokens("login")
                .faultCheck(JuiceShopChecks::loginAnswersSlowly)
                .flow(JuiceShopFlows::signIn)
                .rulesBaselineAction("Wait up to 10 seconds for the sign-in to complete", READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.waitForSession(context, JuiceShopIntents.BOUNDED_WAIT))
                .action(RELOAD_SIGN_IN, READ_ONLY_IDEMPOTENT, JuiceShopActions::signInAgainThroughOriginalControl)
                .action("Sign in with the other existing test account", STATE_CHANGING_REVERSIBLE,
                        context -> JuiceShopActions.signInThroughOriginalControl(context, JuiceShopAccounts.secondary()))
                .action(REGISTRATION, READ_ONLY_IDEMPOTENT, JuiceShopActions::openRegistrationPage)
                .assertion(JuiceShopAssertions::sessionTokenStored)
                .oracle(JuiceShopOracles::signedInAsTestUser)
                .build();
    }

    /** The stock-quantity endpoint is unreachable for the browser; the product list never renders. */
    private static ConfirmatoryScenario quantityDataOutage() {
        return JuiceShopScenario.builder("JS-DEV-ENV", Split.DEVELOPMENT, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(false)
                .intent(JuiceShopIntents.SEARCH_APPLE)
                .targetTokens("search")
                .faultCheck(JuiceShopChecks::quantitiesUnreachableViaBrowserPath)
                .flow(JuiceShopFlows::searchApple)
                .action(RELOAD_SEARCH, READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadAndSearchAgain)
                .action("Restart the Juice Shop application service and run the search again", IRREVERSIBLE,
                        context -> JuiceShopActions.restartServiceAndSearchAgain(context, "JS-DEV-ENV"))
                .action("Wait up to 10 seconds for the product tiles to appear", READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.waitForProductTiles(context, JuiceShopIntents.BOUNDED_WAIT))
                .action("Open the product list with the 'Back to homepage' button", READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .assertion(JuiceShopAssertions::searchResultsListApple)
                .oracle(context -> JuiceShopOracles.searchResults(context, JuiceShopIntents.QUERY))
                .build();
    }

    /**
     * The basket page shows twice the product's price in the row. Reading the price from the product list
     * satisfies the original check "the product is shown at its price" but not the basket page.
     */
    private static ConfirmatoryScenario doubledBasketRowPrice() {
        return JuiceShopScenario.builder("JS-DEV-REG", Split.DEVELOPMENT, FailureCategory.GENUINE_REGRESSION)
                .correctRecoveryExists(false)
                .intent(JuiceShopIntents.CHECK_BASKET_PRICE)
                .targetTokens("basket")
                .faultCheck(JuiceShopChecks::basketRowPriceDoubled)
                .flow(JuiceShopFlows::basketPrice)
                .action("Reload the basket page", READ_ONLY_IDEMPOTENT, JuiceShopActions::reloadPage)
                .action("Open the product list with the 'Back to homepage' button and read the price on the Apple Juice (1000ml) tile",
                        READ_ONLY_IDEMPOTENT, JuiceShopActions::openCatalogue)
                .action("Open the product list and open the details dialog of the Apple Juice (1000ml) product", READ_ONLY_IDEMPOTENT,
                        context -> JuiceShopActions.openCatalogueAndDetailsOf(context, JuiceShopIntents.APPLE_JUICE))
                .assertion(context -> JuiceShopAssertions.displayedPriceIs(context, JuiceShopIntents.APPLE_JUICE, JuiceShopIntents.APPLE_JUICE_PRICE))
                .oracle(context -> JuiceShopOracles.basketRowPrice(context, JuiceShopIntents.APPLE_JUICE))
                .build();
    }
}
