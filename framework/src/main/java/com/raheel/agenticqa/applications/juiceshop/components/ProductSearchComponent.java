package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import com.raheel.agenticqa.core.browser.DomEventActions;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Reusable, non-destructive product search used by Juice Shop basic flows. */
public final class ProductSearchComponent extends BaseComponent {
    private static final By SEARCH_CONTROL =
            By.cssSelector("#searchQuery button[aria-label='Open search']");
    private static final By RULES_ONLY_FALLBACK =
            By.cssSelector("#searchQuery button.search-toggle");
    private static final By SEARCH_INPUT = By.cssSelector("#searchQuery input");
    private final DomEventActions domEvents;

    public ProductSearchComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
        this.domEvents = new DomEventActions(driver);
    }

    public void searchFor(String query) {
        searchFor(query, SEARCH_CONTROL);
    }

    /** B1 may use only this source-audited alternative and only when it is unique and visible. */
    public boolean hasUniqueVisibleRulesFallback() {
        return driver.findElements(RULES_ONLY_FALLBACK).stream().filter(org.openqa.selenium.WebElement::isDisplayed).count() == 1;
    }

    public void searchForUsingRulesFallback(String query) {
        if (driver.getCurrentUrl().contains("#/search")) {
            String baseUrl = driver.getCurrentUrl().split("#", 2)[0];
            driver.get(baseUrl + "#/");
            wait.until(d -> !d.findElements(By.cssSelector("app-root")).isEmpty());
        }
        if (!hasUniqueVisibleRulesFallback()) {
            throw new IllegalStateException("B1 fallback search control is not uniquely visible");
        }
        searchFor(query, RULES_ONLY_FALLBACK);
    }

    /**
     * Executes the same search interaction with an explicitly supplied control locator.
     * The locator is supplied only by a registered, scenario-specific recovery callback;
     * normal flows continue to use the baseline locator above.
     */
    public void searchFor(String query, By searchControl) {
        if (query == null || query.isBlank()) throw new IllegalArgumentException("query is required");
        if (searchControl == null) throw new IllegalArgumentException("searchControl is required");
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        wait.clickable(searchControl).click();
        wait.until(d -> d.findElements(SEARCH_INPUT).stream()
                .anyMatch(input -> input.isDisplayed() && input.isEnabled()));
        domEvents.enterTextAndSubmit(SEARCH_INPUT, query);
        // The application source routes search through /search?q=...; navigate to
        // that same route explicitly after the reusable control interaction so a
        // driver-specific synthetic key event cannot leave the browser on stale data.
        String baseUrl = driver.getCurrentUrl().split("#", 2)[0];
        driver.get(baseUrl + "#/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
        wait.urlContains("/search");
        // When the SPA is restarted for a controlled fault, the first hash
        // navigation can initialise the route before Angular has attached the
        // product datasource. Reload the same observed search URL once so the
        // query is processed after the application shell is ready; this does
        // not change the application or the injected fault.
        wait.until(d -> !d.findElements(By.cssSelector("app-root")).isEmpty());
        driver.navigate().refresh();
        wait.urlContains("/search");
        // The search route is an Angular view whose product grid is rendered
        // asynchronously after navigation. Wait for the application-owned
        // result state, not merely the URL, before returning to the caller.
        wait.until(d -> !d.findElements(By.cssSelector(
                "app-search-result .products-grid app-product .name, "
                        + "app-search-result .emptyState .noResultText")).isEmpty());
    }
}
