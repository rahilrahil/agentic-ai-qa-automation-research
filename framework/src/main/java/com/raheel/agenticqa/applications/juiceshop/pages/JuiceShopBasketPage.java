package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Basket page delegates product assertions and navigation to one focused page object. */
public final class JuiceShopBasketPage extends BasePage {
    private static final By CHECKOUT = By.id("checkoutButton");
    private static final By CART = By.cssSelector("button[aria-label='Show the shopping cart']");
    public JuiceShopBasketPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }
    public JuiceShopBasketPage open(String baseUrl) {
        driver.get((baseUrl.endsWith("/") ? baseUrl : baseUrl + "/") + "#/basket");
        wait.visible(CHECKOUT); return this;
    }
    public void checkout() { wait.clickable(CHECKOUT).click(); }
    public boolean containsProduct(String name) { return driver.getPageSource().contains(name); }
    public static By cartButton() { return CART; }
}
