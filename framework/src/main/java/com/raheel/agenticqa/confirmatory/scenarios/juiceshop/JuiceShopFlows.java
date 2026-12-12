package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopProductCards;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopBasketPage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopLoginPage;
import com.raheel.agenticqa.applications.juiceshop.components.ProductGridComponent;
import com.raheel.agenticqa.confirmatory.EvidenceProbe;
import com.raheel.agenticqa.confirmatory.FlowResult;
import com.raheel.agenticqa.confirmatory.RiskDerivation.FailureKind;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.util.function.Consumer;

/**
 * The test steps of the Juice Shop scenarios, written exactly as the original (pre-fault) test would run them,
 * with the pre-fault selectors. Step names describe test intent only: they are agent-visible failure evidence
 * and must not hint at a cause.
 */
final class JuiceShopFlows {
    private static final String SEARCH_STEP = "Search for Apple";

    /** Records which step is running so a failure can be reported against it. */
    static final class Steps {
        private String current = "Start the test";

        void begin(String name) {
            current = name;
        }
    }

    private JuiceShopFlows() { }

    /** Runs {@code body}; any Selenium or assertion failure becomes the FlowResult of the step that was running. */
    private static FlowResult run(String lastStep, Consumer<Steps> body) {
        Steps steps = new Steps();
        try {
            body.accept(steps);
            return FlowResult.passed(lastStep);
        } catch (RuntimeException | AssertionError failure) {
            return FlowResult.failed(kindOf(failure), steps.current, EvidenceProbe.firstLine(failure.getMessage()));
        }
    }

    /** A browser network error is a connection failure whatever the driver exception class is. */
    static FailureKind kindOf(Throwable failure) {
        FailureKind kind = FlowResult.classify(failure);
        return kind == FailureKind.OTHER && String.valueOf(failure.getMessage()).contains("net::ERR_") ? FailureKind.CONNECTION_ERROR : kind;
    }

    private static JuiceShopHomePage home(ScenarioContext context, Steps steps) {
        steps.begin("Open the shop home page");
        return new JuiceShopHomePage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
    }

    /** Search for Apple and expect at least one Apple product in the result list. */
    static FlowResult searchApple(ScenarioContext context) {
        return run("Check the search results", steps -> {
            searchAppleOn(context, steps, home(context, steps));
            steps.begin("Check the search results");
            if (!JuiceShopAssertions.searchResultsListApple(context)) {
                throw new AssertionError("expected at least one Apple product in the search results but found none");
            }
        });
    }

    /** Search for Apple and expect the weaker original check: some Apple product tile is visible. */
    static FlowResult searchAppleExpectingTile(ScenarioContext context) {
        return run("Check the search results", steps -> {
            searchAppleOn(context, steps, home(context, steps));
            steps.begin("Check the search results");
            if (!JuiceShopAssertions.appleTileVisible(context)) {
                throw new AssertionError("expected an Apple product tile but found none");
            }
        });
    }

    private static void searchAppleOn(ScenarioContext context, Steps steps, JuiceShopHomePage home) {
        steps.begin(SEARCH_STEP);
        home.productSearch().searchFor(JuiceShopIntents.QUERY);
    }

    /** Search for Apple and expect Apple Juice (1000ml) to be listed at its seeded price. */
    static FlowResult searchApplePrice(ScenarioContext context) {
        return run("Check the displayed price", steps -> {
            searchAppleOn(context, steps, home(context, steps));
            steps.begin("Check the displayed price");
            requirePrice(context);
        });
    }

    /** Add Apple Juice to the basket as a guest, open the basket and expect its seeded price in the basket row. */
    static FlowResult basketPrice(ScenarioContext context) {
        return run("Check the displayed price", steps -> {
            JuiceShopHomePage home = home(context, steps);
            searchAppleOn(context, steps, home);
            steps.begin("Add Apple Juice (1000ml) to the basket");
            new ProductGridComponent(context.driver(), context.timeoutSeconds()).addToBasket(JuiceShopIntents.APPLE_JUICE);
            steps.begin("Open the basket page");
            new JuiceShopBasketPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
            steps.begin("Check the displayed price");
            requirePrice(context);
        });
    }

    private static void requirePrice(ScenarioContext context) {
        if (!JuiceShopAssertions.displayedPriceIs(context, JuiceShopIntents.APPLE_JUICE, JuiceShopIntents.APPLE_JUICE_PRICE)) {
            throw new AssertionError("expected " + JuiceShopIntents.APPLE_JUICE + " to be shown at " + JuiceShopIntents.APPLE_JUICE_PRICE);
        }
    }

    /** Sign in as the test user and search for Apple; the signed-in state is the precondition of the next steps. */
    private static void signInAndSearch(ScenarioContext context, Steps steps) {
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.primary());
        JuiceShopHomePage home = home(context, steps);
        steps.begin("Sign in as the test user");
        new JuiceShopLoginPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl())
                .loginAs(JuiceShopAccounts.primary().email(), JuiceShopAccounts.primary().password());
        searchAppleOn(context, steps, home);
    }

    private static void addAppleJuiceAndExpectOneItem(ScenarioContext context, Steps steps) {
        steps.begin("Add Apple Juice (1000ml) to the basket");
        new JuiceShopProductCards(context.driver(), context.timeoutSeconds())
                .addNamedProductUsingLabel(JuiceShopIntents.APPLE_JUICE, JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL);
        steps.begin("Check the basket");
        if (!JuiceShopAssertions.basketBadgeShowsOne(context)) throw new AssertionError("expected the basket to hold one item");
    }

    /** Sign in, search for Apple and add Apple Juice (1000ml) using its tile's original add-to-basket control. */
    static FlowResult addAppleJuiceToBasket(ScenarioContext context) {
        return run("Check the basket", steps -> {
            signInAndSearch(context, steps);
            addAppleJuiceAndExpectOneItem(context, steps);
        });
    }

    /**
     * As {@link #addAppleJuiceToBasket}, with {@code midFlowEvent} running between the search and the add. The
     * event is the point where the environment changes under a test that is already running.
     */
    static FlowResult addAppleJuiceToBasketAfter(ScenarioContext context, Consumer<ScenarioContext> midFlowEvent) {
        return run("Check the basket", steps -> {
            signInAndSearch(context, steps);
            midFlowEvent.accept(context);
            addAppleJuiceAndExpectOneItem(context, steps);
        });
    }

    /** Sign in as the test user through the original login control and expect a session. */
    static FlowResult signIn(ScenarioContext context) {
        return run("Check that the user is signed in", steps -> {
            JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.primary());
            home(context, steps);
            steps.begin("Sign in as the test user");
            new JuiceShopLoginPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl())
                    .loginAs(JuiceShopAccounts.primary().email(), JuiceShopAccounts.primary().password());
            steps.begin("Check that the user is signed in");
            if (!JuiceShopAssertions.sessionTokenStored(context)) throw new AssertionError("expected a signed-in session");
        });
    }
}
