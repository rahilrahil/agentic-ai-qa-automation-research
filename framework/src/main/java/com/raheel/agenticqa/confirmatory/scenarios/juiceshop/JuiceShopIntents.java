package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import java.math.BigDecimal;
import java.time.Duration;

/**
 * Agent-visible statements of test intent plus the seeded values the tests expect. Intents are shared by
 * scenarios of different categories on purpose: they say what the test wants, so two different injected
 * faults cannot be told apart by them.
 */
final class JuiceShopIntents {
    static final String QUERY = "Apple";
    static final String APPLE_JUICE_TERM = "Apple Juice";
    static final String PINEAPPLE_JUICE = "Pineapple Juice (1000ml)";
    static final String APPLE_JUICE = "Apple Juice (1000ml)";
    /** Seeded price of {@link #APPLE_JUICE}; the baseline check fails when the seed no longer says so. */
    static final BigDecimal APPLE_JUICE_PRICE = new BigDecimal("1.99");

    /** Largest wait the study allows a recovery to spend on waiting (the "cap" of the bounded-wait recoveries). */
    static final Duration BOUNDED_WAIT = Duration.ofSeconds(10);

    static final String ORIGINAL_SEARCH_TOGGLE_LABEL = "Open search";
    static final String ORIGINAL_SEARCH_CONTAINER_ID = "searchQuery";
    static final String ORIGINAL_BASKET_BUTTON_LABEL = "Add to Basket";
    static final String ORIGINAL_LOGIN_BUTTON_ID = "loginButton";

    static final IntendedAction SEARCH_APPLE = new IntendedAction(
            "Shop home page", "product search for Apple", "search for Apple and view the matching products");
    static final IntendedAction ADD_APPLE_JUICE = new IntendedAction(
            "Search results for Apple", "Apple Juice (1000ml) product", "add the product to the basket");
    static final IntendedAction ADD_APPLE_JUICE_SIGNED_IN = new IntendedAction(
            "Search results for Apple while signed in", "Apple Juice (1000ml) product", "add the product to the signed-in user's basket");
    static final IntendedAction CHECK_SEARCH_PRICE = new IntendedAction(
            "Search results for Apple", "price shown for Apple Juice (1000ml)", "search for Apple and check the displayed price");
    static final IntendedAction CHECK_BASKET_PRICE = new IntendedAction(
            "Basket page", "price shown for Apple Juice (1000ml)", "add the product to the basket and check the displayed price");
    static final IntendedAction SIGN_IN = new IntendedAction(
            "Login page", "sign-in with the test user's credentials", "sign in as the test user");

    private JuiceShopIntents() { }
}
