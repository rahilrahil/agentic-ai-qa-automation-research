package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import com.raheel.agenticqa.applications.juiceshop.components.ProductGridComponent;
import com.raheel.agenticqa.applications.juiceshop.components.ProductSearchComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Juice Shop shell page; the product area is delegated to a granular component. */
public final class JuiceShopHomePage extends BasePage {
    private static final By APP_ROOT = By.cssSelector("app-root");
    private static final By DISMISS_WELCOME = By.cssSelector("button[aria-label='Close Welcome Banner']");
    private final int timeoutSeconds;

    public JuiceShopHomePage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
        // Preserve the configured value when this page delegates work to a component.
        this.timeoutSeconds = timeoutSeconds;
    }

    public JuiceShopHomePage open(String url) {
        driver.get(url);
        wait.visible(APP_ROOT);
        dismissWelcomeBannerIfPresent();
        return this;
    }

    public boolean isReady() {
        return wait.visible(APP_ROOT).isDisplayed();
    }

    public ProductGridComponent productGrid() {
        return new ProductGridComponent(driver, timeoutSeconds);
    }

    public ProductSearchComponent productSearch() {
        return new ProductSearchComponent(driver, timeoutSeconds);
    }

    private void dismissWelcomeBannerIfPresent() {
        if (!driver.findElements(DISMISS_WELCOME).isEmpty()) {
            driver.findElement(DISMISS_WELCOME).click();
        }
    }
}

