package com.raheel.agenticqa.applications.common;

import com.raheel.agenticqa.core.browser.UiWait;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.By;

import java.util.Objects;

/** Shared page mechanics only; application-specific locators stay in their own page/component classes. */
public abstract class BasePage {
    protected final WebDriver driver;
    protected final UiWait wait;

    protected BasePage(WebDriver driver, int timeoutSeconds) {
        this.driver = Objects.requireNonNull(driver, "driver is required");
        this.wait = new UiWait(driver, timeoutSeconds);
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }

    /** Dismisses the application's optional cookie notice so it cannot cover checkout controls. */
    protected void dismissCookieNoticeIfPresent() {
        driver.findElements(By.cssSelector(".cc-window .cc-btn, .cc-window button")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst()
                .ifPresent(org.openqa.selenium.WebElement::click);
    }
}
