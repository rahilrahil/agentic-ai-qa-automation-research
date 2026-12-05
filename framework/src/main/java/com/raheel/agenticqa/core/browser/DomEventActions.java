package com.raheel.agenticqa.core.browser;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.Objects;

/** Reusable DOM-event actions for custom controls that do not expose native input behavior. */
public final class DomEventActions {
    private final WebDriver driver;

    public DomEventActions(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver is required");
    }

    public void click(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
    }

    public void enterTextAndSubmit(By inputLocator, String value) {
        WebElement input = driver.findElement(inputLocator);
        // Set the value and dispatch the application-owned input/keyup events. This
        // avoids clear/sendKeys failures during the component's expand transition
        // while preserving Angular ngModelChange and keyup.enter behavior.
        ((JavascriptExecutor) driver).executeScript("""
                const input = arguments[0];
                input.focus();
                input.value = arguments[1];
                input.dispatchEvent(new Event('input', { bubbles: true }));
                input.dispatchEvent(new KeyboardEvent('keyup', {
                    key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true
                }));
                """, input, value);
    }
}
