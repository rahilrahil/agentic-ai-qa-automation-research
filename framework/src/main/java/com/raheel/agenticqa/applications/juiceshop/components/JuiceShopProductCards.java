package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import java.util.Objects;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Add-to-basket interactions on product tiles, addressed by the accessible label of the button. The label is
 * a parameter because the visible tile text is identical for every button while the accessible label is the
 * part an automated test locates by.
 */
public final class JuiceShopProductCards extends BaseComponent {
    private static final By TILE = By.cssSelector(".products-grid app-product");
    private static final By SNACK_BAR = By.cssSelector(".mat-mdc-snack-bar-container");

    public JuiceShopProductCards(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    /** Adds the named product using the button on its own tile that carries {@code accessibleLabel}. */
    public void addNamedProductUsingLabel(String productName, String accessibleLabel) {
        By button = By.cssSelector("button[aria-label='" + accessibleLabel + "']");
        wait.until(d -> !labelledButtons(tileOf(d, productName), button).isEmpty());
        click(labelledButtons(tileOf(driver, productName), button).get(0));
        awaitBasketConfirmation();
    }

    /** Adds the first product in the list whose tile button carries {@code accessibleLabel}. */
    public void addFirstProductUsingLabel(String accessibleLabel) {
        By button = By.cssSelector(".products-grid app-product button[aria-label='" + accessibleLabel + "']");
        wait.until(d -> d.findElements(button).stream().anyMatch(WebElement::isDisplayed));
        click(driver.findElements(button).stream().filter(WebElement::isDisplayed).findFirst().orElseThrow());
        awaitBasketConfirmation();
    }

    private java.util.List<WebElement> labelledButtons(WebElement tile, By button) {
        return tile == null ? java.util.List.of() : tile.findElements(button).stream().filter(WebElement::isDisplayed).toList();
    }

    private WebElement tileOf(WebDriver source, String productName) {
        Objects.requireNonNull(productName, "productName is required");
        return source.findElements(TILE).stream().filter(WebElement::isDisplayed)
                .filter(tile -> tile.findElements(By.cssSelector(".name")).stream().anyMatch(n -> n.getText().trim().equals(productName)))
                .findFirst().orElse(null);
    }

    private void click(WebElement button) {
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
        wait.until(ignored -> button.isDisplayed() && button.isEnabled());
        button.click();
    }

    private void awaitBasketConfirmation() {
        wait.until(d -> d.findElements(SNACK_BAR).stream()
                .anyMatch(snack -> snack.isDisplayed() && snack.getText().toLowerCase().contains("basket")));
    }
}
