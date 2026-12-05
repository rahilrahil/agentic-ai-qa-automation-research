package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.Locale;
import org.openqa.selenium.TimeoutException;

/** Reusable product-list region kept separate from navigation, basket and dialog behavior. */
public final class ProductGridComponent extends BaseComponent {
    // Juice Shop 20.3 uses a CSS grid of app-product components (not the old mat-grid-list).
    private static final By PRODUCT_CARD = By.cssSelector(".products-grid app-product");
    private static final By PRODUCT_NAME = By.cssSelector(".products-grid app-product .name");

    public ProductGridComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public int visibleProductCount() {
        wait.visible(PRODUCT_CARD);
        return driver.findElements(PRODUCT_CARD).stream().filter(element -> element.isDisplayed()).toList().size();
    }

    public boolean containsVisibleProductNamed(String expectedText) {
        wait.visible(PRODUCT_NAME);
        String normalizedExpected = expectedText.toLowerCase(Locale.ROOT);
        return driver.findElements(PRODUCT_NAME).stream()
                .filter(element -> element.isDisplayed())
                .map(element -> element.getText().toLowerCase(Locale.ROOT))
                .anyMatch(name -> name.contains(normalizedExpected));
    }

    /**
     * Returns the application-owned empty-result state from search-result.component.html.
     * This is intentionally separate from product-card lookup so an empty result cannot
     * be mistaken for stale cards left from the pre-search page.
     */
    public boolean showsEmptySearchResult() {
        try {
            return wait.until(d -> {
                boolean emptyCard = d.findElements(By.cssSelector(".emptyState .noResultText")).stream()
                        .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                boolean product = d.findElements(PRODUCT_NAME).stream()
                        .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                return emptyCard || product;
            }) && driver.findElements(By.cssSelector(".emptyState .noResultText")).stream()
                    .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
        } catch (TimeoutException ignored) {
            return false;
        }
    }

    public void openDetails(String productName) {
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        card(productName).findElement(By.cssSelector("[aria-label='Click for more information about the product']")).click();
    }

    public void addToBasket(String productName) {
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        org.openqa.selenium.WebElement button = card(productName)
                .findElement(By.cssSelector("button[aria-label='Add to basket'], button.btn-basket"));
        wait.until(ignored -> button.isDisplayed() && button.isEnabled());
        button.click();
        wait.until(d -> d.findElements(By.cssSelector(".mat-mdc-snack-bar-container")).stream()
                .anyMatch(snack -> snack.isDisplayed() && snack.getText().toLowerCase().contains("basket")));
    }

    private org.openqa.selenium.WebElement card(String productName) {
        wait.visible(PRODUCT_CARD);
        return driver.findElements(PRODUCT_CARD).stream()
                .filter(card -> card.isDisplayed() && card.findElement(By.cssSelector(".name")).getText().trim().equalsIgnoreCase(productName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Product was not visible: " + productName));
    }
}
