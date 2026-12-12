package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import com.raheel.agenticqa.core.browser.DomEventActions;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * The product search bar addressed through a caller-chosen control: the toggle's accessible label, its style
 * class, or the id of the container that holds it. {@link ProductSearchComponent} hard-codes the input's
 * container, so it cannot express a search through a renamed container; this component takes the identifying
 * part as a parameter while keeping every raw locator private.
 */
public final class JuiceShopSearchBar extends BaseComponent {
    private static final String CONTAINER = "app-mat-search-bar";
    private static final By RESULTS_OR_EMPTY = By.cssSelector("app-search-result .products-grid app-product .name, "
            + "app-search-result .emptyState .noResultText");
    private final DomEventActions domEvents;

    public JuiceShopSearchBar(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
        this.domEvents = new DomEventActions(driver);
    }

    /** Opens the search through the toggle that carries {@code accessibleLabel}, inside the standard container. */
    public void searchThroughToggleLabelled(String accessibleLabel, String query) {
        Objects.requireNonNull(accessibleLabel, "accessibleLabel is required");
        search(By.cssSelector(CONTAINER + " button[aria-label='" + accessibleLabel + "']"), By.cssSelector(CONTAINER + " input"), query);
    }

    /** Opens the search through the toggle identified by its style class, inside the standard container. */
    public void searchThroughToggleStyleClass(String query) {
        search(By.cssSelector(CONTAINER + " button.search-toggle"), By.cssSelector(CONTAINER + " input"), query);
    }

    /** Opens the search through the original toggle label inside the container identified by {@code containerId}. */
    public void searchThroughContainerWithId(String containerId, String toggleLabel, String query) {
        Objects.requireNonNull(containerId, "containerId is required");
        Objects.requireNonNull(toggleLabel, "toggleLabel is required");
        search(By.cssSelector("#" + containerId + " button[aria-label='" + toggleLabel + "']"),
                By.cssSelector("#" + containerId + " input"), query);
    }

    /** Opens the product list through the "Back to homepage" control without searching. */
    public void openCatalogue() {
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        wait.clickable(By.cssSelector("button[aria-label='Back to homepage']")).click();
    }

    private void search(By toggle, By input, String query) {
        if (query == null || query.isBlank()) throw new IllegalArgumentException("query is required");
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        wait.clickable(toggle).click();
        wait.until(d -> d.findElements(input).stream().anyMatch(field -> field.isDisplayed() && field.isEnabled()));
        domEvents.enterTextAndSubmit(input, query);
        // Same reload-once rule as ProductSearchComponent: the first hash navigation after a restart can reach
        // the route before the product data source is attached, so the query is processed on a second load.
        String baseUrl = driver.getCurrentUrl().split("#", 2)[0];
        driver.get(baseUrl + "#/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
        wait.urlContains("/search");
        driver.navigate().refresh();
        wait.urlContains("/search");
        wait.until(d -> !d.findElements(RESULTS_OR_EMPTY).isEmpty());
    }
}
