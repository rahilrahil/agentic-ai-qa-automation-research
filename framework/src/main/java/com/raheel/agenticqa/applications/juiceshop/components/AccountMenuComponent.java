package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import com.raheel.agenticqa.core.browser.DomEventActions;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.interactions.Actions;

/** Encapsulates account-state checks and logout while keeping menu mechanics out of workflows. */
public final class AccountMenuComponent extends BaseComponent {
    private static final By ACCOUNT_BUTTON = By.id("navbarAccount");
    private static final By LOGOUT_BUTTON = By.id("navbarLogoutButton");
    private final DomEventActions domEvents;

    public AccountMenuComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
        this.domEvents = new DomEventActions(driver);
    }

    public boolean isLoggedIn() {
        open();
        boolean visible = wait.visible(LOGOUT_BUTTON).isDisplayed();
        close();
        return visible;
    }

    public boolean isLoggedOut() {
        // Logout removes the token before navigating home. Checking that state
        // independently avoids coupling verification to another menu animation.
        Object token = ((JavascriptExecutor) driver)
                .executeScript("return window.localStorage.getItem('token');");
        return token == null;
    }

    public void logout() {
        open();
        domEvents.click(wait.clickable(LOGOUT_BUTTON));
        wait.until(ignored -> ((JavascriptExecutor) driver)
                .executeScript("return window.localStorage.getItem('token');") == null);
    }

    private void open() {
        domEvents.click(wait.clickable(ACCOUNT_BUTTON));
        // Material renders menu items in a separate overlay; the expanded state
        // is the reliable signal that the overlay is ready for interaction.
        wait.attributeEquals(ACCOUNT_BUTTON, "aria-expanded", "true");
    }

    private void close() {
        // Escape closes the Material menu without navigating or changing application state.
        new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        wait.attributeEquals(ACCOUNT_BUTTON, "aria-expanded", "false");
    }
}
