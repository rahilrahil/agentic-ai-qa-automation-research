package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.Locale;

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
}

