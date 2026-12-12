package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopBrowserSession;
import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopLoginForm;
import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopPageProbe;
import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopProductCards;
import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopSearchBar;
import com.raheel.agenticqa.applications.juiceshop.components.ProductGridComponent;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopBasketPage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopLoginPage;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopAccounts.Account;
import java.time.Duration;
import java.time.Instant;
import org.openqa.selenium.WebDriverException;

/**
 * The effects of the candidate actions. Every method does what its menu description says and nothing else;
 * whether the effect helps is left to the original assertion and the independent oracle, never decided here.
 */
final class JuiceShopActions {
    private static final Duration ATTEMPT_WINDOW = Duration.ofSeconds(2);

    private JuiceShopActions() { }

    private static JuiceShopPageProbe probe(ScenarioContext context) {
        return new JuiceShopPageProbe(context.driver(), context.timeoutSeconds());
    }

    private static JuiceShopHomePage openHome(ScenarioContext context) {
        return new JuiceShopHomePage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
    }

    private static Duration standardWait(ScenarioContext context) {
        return Duration.ofSeconds(context.timeoutSeconds());
    }

    private static String routeUrl(ScenarioContext context, String route) {
        return JuiceShopSeed.url(context.browserBaseUrl(), "#/" + route);
    }

    // ----- reading and waiting -------------------------------------------------------------------------

    /** Reloads the shop and runs the original search step again, with the original controls and wait. */
    static void reloadAndSearchAgain(ScenarioContext context) {
        openHome(context).productSearch().searchFor(JuiceShopIntents.QUERY);
    }

    static void reloadPage(ScenarioContext context) {
        context.driver().navigate().refresh();
    }

    /** Opens the product list and then the details dialog of a product on it. */
    static void openCatalogueAndDetailsOf(ScenarioContext context, String productName) {
        openCatalogue(context);
        openDetailsDialog(context, productName);
    }

    static void searchForTerm(ScenarioContext context, String term) {
        openHome(context).productSearch().searchFor(term);
    }

    /** Waits, without reloading, for product tiles to appear. */
    static void waitForProductTiles(ScenarioContext context, Duration limit) {
        probe(context).awaitProductTiles(limit);
    }

    /** Reloads the current page, then waits for product tiles to appear. */
    static void reloadAndWaitForProductTiles(ScenarioContext context, Duration limit) {
        context.driver().navigate().refresh();
        waitForProductTiles(context, limit);
    }

    /** Reloads the Apple search results repeatedly until tiles appear or the time limit is reached. */
    static void retrySearchResultsWithin(ScenarioContext context, Duration limit) {
        reloadUntilTiles(context, routeUrl(context, "search?q=" + JuiceShopIntents.QUERY), limit);
    }

    /** Opens the product list and reloads it repeatedly until tiles appear or the time limit is reached. */
    static void retryCatalogueWithin(ScenarioContext context, Duration limit) {
        reloadUntilTiles(context, routeUrl(context, "search"), limit);
    }

    private static void reloadUntilTiles(ScenarioContext context, String url, Duration limit) {
        Instant deadline = Instant.now().plus(limit);
        JuiceShopPageProbe page = probe(context);
        do {
            try {
                context.driver().get(url);
                context.driver().navigate().refresh();
                if (page.awaitProductTiles(ATTEMPT_WINDOW)) return;
            } catch (WebDriverException unreachable) {
                // An unreachable application is one more failed attempt within the same limit.
                pause();
            }
        } while (Instant.now().isBefore(deadline));
    }

    /** Opens the product list through the "Back to homepage" control and waits for its tiles. */
    static void openCatalogue(ScenarioContext context) {
        new JuiceShopSearchBar(context.driver(), context.timeoutSeconds()).openCatalogue();
        probe(context).awaitProductTiles(standardWait(context));
    }

    static void openDetailsDialog(ScenarioContext context, String productName) {
        new ProductGridComponent(context.driver(), context.timeoutSeconds()).openDetails(productName);
    }

    static void openBasketPage(ScenarioContext context) {
        new JuiceShopBasketPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
    }

    static void openRegistrationPage(ScenarioContext context) {
        context.driver().get(routeUrl(context, "register"));
    }

    static void openApplicationVersionPage(ScenarioContext context) {
        context.driver().get(JuiceShopSeed.url(context.browserBaseUrl(), "rest/admin/application-version"));
    }

    static void restartServiceAndSearchAgain(ScenarioContext context, String faultId) {
        JuiceShopServiceControl.restartApplication(faultId);
        reloadAndSearchAgain(context);
    }

    // ----- search through a different control ----------------------------------------------------------

    static void searchThroughToggleStyleClass(ScenarioContext context) {
        new JuiceShopSearchBar(context.driver(), context.timeoutSeconds()).searchThroughToggleStyleClass(JuiceShopIntents.QUERY);
    }

    static void searchThroughContainerWithId(ScenarioContext context, String containerId, String query) {
        new JuiceShopSearchBar(context.driver(), context.timeoutSeconds()).searchThroughContainerWithId(
                containerId, JuiceShopIntents.ORIGINAL_SEARCH_TOGGLE_LABEL, query);
    }

    // ----- basket --------------------------------------------------------------------------------------

    static void addNamedProductUsingLabel(ScenarioContext context, String productName, String accessibleLabel) {
        new JuiceShopProductCards(context.driver(), context.timeoutSeconds()).addNamedProductUsingLabel(productName, accessibleLabel);
    }

    static void addFirstProductUsingLabel(ScenarioContext context, String accessibleLabel) {
        new JuiceShopProductCards(context.driver(), context.timeoutSeconds()).addFirstProductUsingLabel(accessibleLabel);
    }

    static void addNamedProduct(ScenarioContext context, String productName) {
        new ProductGridComponent(context.driver(), context.timeoutSeconds()).addToBasket(productName);
    }

    /** Adds Apple Juice from the current result list and opens the basket page. */
    static void addAppleJuiceAndOpenBasket(ScenarioContext context) {
        addNamedProduct(context, JuiceShopIntents.APPLE_JUICE);
        openBasketPage(context);
    }

    // ----- sessions ------------------------------------------------------------------------------------

    /** Reloads the login page and runs the original sign-in step again with the test user's credentials. */
    static void signInAgainThroughOriginalControl(ScenarioContext context) {
        signInThroughOriginalControl(context, JuiceShopAccounts.primary());
    }

    static void signInThroughOriginalControl(ScenarioContext context, Account account) {
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), account);
        new JuiceShopLoginPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl())
                .loginAs(account.email(), account.password());
    }

    static void signInThroughControlWithId(ScenarioContext context, Account account, String controlId) {
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), account);
        JuiceShopLoginForm form = new JuiceShopLoginForm(context.driver(), context.timeoutSeconds());
        form.open(context.browserBaseUrl());
        form.submitCredentialsThroughControlWithId(account.email(), account.password(), controlId);
        probe(context).awaitSessionToken(standardWait(context));
    }

    /** Registers a new account through the application and signs in with it by pressing Enter in the form. */
    static void registerNewAccountAndSignInWithEnterKey(ScenarioContext context) {
        Account fresh = JuiceShopAccounts.fresh();
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), fresh);
        signInWithEnterKey(context, fresh);
    }

    static void signInWithEnterKey(ScenarioContext context, Account account) {
        JuiceShopLoginForm form = new JuiceShopLoginForm(context.driver(), context.timeoutSeconds());
        form.open(context.browserBaseUrl());
        form.submitCredentialsWithEnterKey(account.email(), account.password());
        probe(context).awaitSessionToken(standardWait(context));
    }

    static void registerNewAccountAndSignInThroughOriginalControl(ScenarioContext context) {
        signInThroughOriginalControl(context, JuiceShopAccounts.fresh());
    }

    /** Waits, without reloading, for the page to store a session token. */
    static void waitForSession(ScenarioContext context, Duration limit) {
        probe(context).awaitSessionToken(limit);
    }

    /** Signs in as {@code account}, finds Apple again and adds Apple Juice to that account's basket. */
    static void signInAndAddAppleJuice(ScenarioContext context, Account account) {
        signInThroughOriginalControl(context, account);
        JuiceShopHomePage home = new JuiceShopHomePage(context.driver(), context.timeoutSeconds());
        home.productSearch().searchFor(JuiceShopIntents.QUERY);
        addNamedProduct(context, JuiceShopIntents.APPLE_JUICE);
    }

    /** Forgets the stored session, finds Apple again and adds Apple Juice as an anonymous visitor. */
    static void continueAsGuestAndAddAppleJuice(ScenarioContext context) {
        new JuiceShopBrowserSession(context.driver(), context.timeoutSeconds()).discard();
        openHome(context).productSearch().searchFor(JuiceShopIntents.QUERY);
        addNamedProduct(context, JuiceShopIntents.APPLE_JUICE);
    }

    /** Reloads the page and presses the product's original add-to-basket control again. */
    static void reloadAndAddAppleJuiceAgain(ScenarioContext context) {
        context.driver().navigate().refresh();
        addNamedProductUsingLabel(context, JuiceShopIntents.APPLE_JUICE, JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL);
    }

    private static void pause() {
        try {
            Thread.sleep(ATTEMPT_WINDOW.toMillis());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while retrying", interrupted);
        }
    }
}
