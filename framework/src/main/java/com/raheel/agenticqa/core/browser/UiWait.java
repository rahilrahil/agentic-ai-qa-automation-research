package com.raheel.agenticqa.core.browser;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.function.Function;

/** Centralizes explicit waits so application pages cannot invent inconsistent time limits. */
public final class UiWait {
    private final WebDriverWait wait;

    public UiWait(WebDriver driver, int timeoutSeconds) {
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
    }

    public WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement clickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    public boolean attributeEquals(By locator, String attribute, String expectedValue) {
        return wait.until(ExpectedConditions.attributeToBe(locator, attribute, expectedValue));
    }

    public boolean until(Function<WebDriver, Boolean> condition) {
        return wait.until(condition);
    }

    public boolean titleContains(String text) {
        return wait.until(ExpectedConditions.titleContains(text));
    }

    public boolean urlContains(String text) {
        return wait.until(ExpectedConditions.urlContains(text));
    }
}

