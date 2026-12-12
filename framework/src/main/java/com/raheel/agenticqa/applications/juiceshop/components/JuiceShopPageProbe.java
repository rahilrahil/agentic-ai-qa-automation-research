package com.raheel.agenticqa.applications.juiceshop.components;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raheel.agenticqa.applications.common.BaseComponent;
import com.raheel.agenticqa.core.browser.UiWait;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Read-only observation of what a person would currently see in the shop. It never clicks, types or
 * navigates, so research assertions and oracles can inspect the page without altering the state under test.
 * Waiting methods only poll for something to appear.
 */
public final class JuiceShopPageProbe extends BaseComponent {
    private static final By TILE_NAMES = By.cssSelector(".products-grid app-product .name");
    private static final By TILES = By.cssSelector(".products-grid app-product");
    private static final By EMPTY_STATE = By.cssSelector(".emptyState .noResultText");
    private static final By HEADING = By.cssSelector(".heading");
    private static final By BASKET_BADGE = By.cssSelector(".warn-notification");
    private static final By BASKET_ROWS = By.cssSelector("app-purchase-basket mat-row");
    private static final By SEARCH_CONTAINER = By.cssSelector("app-mat-search-bar");
    private static final By SEARCH_TOGGLE = By.cssSelector("app-mat-search-bar button.search-toggle");
    private static final By LOGIN_SUBMIT = By.cssSelector("form button[type='submit']");
    private static final Pattern PRICE = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*¤");
    private static final ObjectMapper JSON = new ObjectMapper();

    public JuiceShopPageProbe(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public List<String> visibleProductNames() {
        return driver.findElements(TILE_NAMES).stream().filter(WebElement::isDisplayed).map(e -> e.getText().trim()).toList();
    }

    public boolean emptyResultShown() {
        return driver.findElements(EMPTY_STATE).stream().anyMatch(WebElement::isDisplayed);
    }

    /** Text of the page heading, for example "Search Results - Apple"; empty when none is shown. */
    public String heading() {
        return driver.findElements(HEADING).stream().filter(WebElement::isDisplayed).map(e -> e.getText().trim())
                .findFirst().orElse("");
    }

    /** Polls until at least one product tile is shown; false when the window ends first. */
    public boolean awaitProductTiles(Duration window) {
        return poll(window, d -> d.findElements(TILES).stream().anyMatch(WebElement::isDisplayed));
    }

    /** Polls until tiles or the empty-result message are shown; false when the window ends first. */
    public boolean awaitProductTilesOrEmptyResult(Duration window) {
        return poll(window, d -> d.findElements(TILES).stream().anyMatch(WebElement::isDisplayed)
                || d.findElements(EMPTY_STATE).stream().anyMatch(WebElement::isDisplayed));
    }

    /** Polls until a session token is stored by the page; false when the window ends first. */
    public boolean awaitSessionToken(Duration window) {
        return poll(window, d -> storedToken().isPresent());
    }

    /** The number shown on the basket badge of the navigation bar, or 0 when none is shown. */
    public int basketBadgeCount() {
        return driver.findElements(BASKET_BADGE).stream().filter(WebElement::isDisplayed).map(e -> e.getText().trim())
                .filter(text -> text.matches("\\d+")).mapToInt(Integer::parseInt).findFirst().orElse(0);
    }

    /**
     * The price the page currently shows for a product: its basket row when the basket is open, otherwise
     * its product tile. Basket rows win because the same product can be listed on both.
     */
    public Optional<BigDecimal> displayedPrice(String productName) {
        Optional<BigDecimal> inBasket = driver.findElements(BASKET_ROWS).stream()
                .filter(row -> row.isDisplayed() && row.getText().contains(productName))
                .map(row -> parsePrice(row.getText())).flatMap(Optional::stream).findFirst();
        return inBasket.isPresent() ? inBasket : tilePrice(productName);
    }

    /**
     * Polls until the page shows a price for the product, then reads it. The basket page and the product list
     * render their rows after the page itself is ready, so a read right after navigation can see nothing yet;
     * when no price appears within the window the result is empty, as it would be for a person looking at it.
     */
    public Optional<BigDecimal> awaitDisplayedPrice(String productName, Duration window) {
        poll(window, d -> displayedPrice(productName).isPresent());
        return displayedPrice(productName);
    }

    /** Polls until the basket page lists a row for the product; false when the window ends first. */
    public boolean awaitBasketRow(String productName, Duration window) {
        return poll(window, d -> basketRowShown(productName));
    }

    /** True when the page lists a basket row for the product, as opposed to only a product tile. */
    public boolean basketRowShown(String productName) {
        return driver.findElements(BASKET_ROWS).stream().anyMatch(row -> row.isDisplayed() && row.getText().contains(productName));
    }

    /** Price printed on the product tile with this exact name. */
    public Optional<BigDecimal> tilePrice(String productName) {
        return driver.findElements(TILES).stream().filter(WebElement::isDisplayed)
                .filter(tile -> tile.findElements(By.cssSelector(".name")).stream().anyMatch(n -> n.getText().trim().equals(productName)))
                .map(tile -> tile.findElements(By.cssSelector(".price")).stream().map(WebElement::getText).findFirst())
                .flatMap(Optional::stream).map(JuiceShopPageProbe::parsePrice).flatMap(Optional::stream).findFirst();
    }

    /** Accessible label of the add-to-basket control on the product tile with this name. */
    public Optional<String> basketControlLabel(String productName) {
        return driver.findElements(TILES).stream().filter(WebElement::isDisplayed)
                .filter(tile -> tile.findElements(By.cssSelector(".name")).stream().anyMatch(n -> n.getText().trim().equals(productName)))
                .flatMap(tile -> tile.findElements(By.cssSelector("button.btn-basket")).stream())
                .map(button -> button.getAttribute("aria-label")).findFirst();
    }

    /** Id attribute of the search bar container, as rendered. */
    public Optional<String> searchContainerId() {
        return driver.findElements(SEARCH_CONTAINER).stream().findFirst().map(e -> e.getAttribute("id"));
    }

    /** Accessible label of the search bar's toggle button, as rendered. */
    public Optional<String> searchToggleLabel() {
        return driver.findElements(SEARCH_TOGGLE).stream().findFirst().map(e -> e.getAttribute("aria-label"));
    }

    /** Id attribute of the submit control of the form on the current page, as rendered. */
    public Optional<String> submitControlId() {
        return driver.findElements(LOGIN_SUBMIT).stream().filter(WebElement::isDisplayed).findFirst().map(e -> e.getAttribute("id"));
    }

    /** E-mail address of the signed-in user according to the page's own session token. */
    public Optional<String> sessionEmail() {
        return storedToken().flatMap(JuiceShopPageProbe::emailOfToken);
    }

    public boolean hasSessionToken() {
        return storedToken().isPresent();
    }

    private Optional<String> storedToken() {
        Object token = ((JavascriptExecutor) driver).executeScript("return window.localStorage.getItem('token');");
        return token == null || token.toString().isBlank() ? Optional.empty() : Optional.of(token.toString());
    }

    private boolean poll(Duration window, java.util.function.Function<WebDriver, Boolean> condition) {
        try {
            return new UiWait(driver, (int) Math.max(1, window.toSeconds())).until(condition);
        } catch (TimeoutException windowEnded) {
            return false;
        }
    }

    static Optional<BigDecimal> parsePrice(String text) {
        Matcher matcher = PRICE.matcher(text == null ? "" : text);
        BigDecimal last = null;
        while (matcher.find()) last = new BigDecimal(matcher.group(1));
        return Optional.ofNullable(last);
    }

    static Optional<String> emailOfToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length < 2) return Optional.empty();
        try {
            JsonNode payload = JSON.readTree(Base64.getUrlDecoder().decode(parts[1]));
            JsonNode email = payload.path("data").path("email");
            return email.isTextual() ? Optional.of(email.asText()) : Optional.empty();
        } catch (IOException | IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
