package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.core.browser.UiWait;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.JavascriptExecutor;

import java.util.List;

/** Dismisses optional Juice Shop overlays before a workflow interaction. */
public final class JuiceShopOverlayHandler {
    private static final By CLOSE_WELCOME = By.cssSelector("button[aria-label='Close Welcome Banner']");
    private static final By COOKIE_DISMISS = By.cssSelector(".cc-window .cc-dismiss, .cc-window .cc-btn");
    private static final By VISIBLE_BACKDROP = By.cssSelector(".cdk-overlay-backdrop-showing");

    private JuiceShopOverlayHandler() {
    }

    public static void dismissIfPresent(WebDriver driver, UiWait wait) {
        long deadline = System.nanoTime() + 1500_000_000L;
        while (System.nanoTime() < deadline) {
            List<WebElement> welcome = visible(driver, CLOSE_WELCOME);
            if (!welcome.isEmpty()) {
                welcome.get(0).click();
                wait.until(d -> visible(d, VISIBLE_BACKDROP).isEmpty());
                break;
            }
            if (visible(driver, VISIBLE_BACKDROP).isEmpty()) break;
            sleepBriefly();
        }
        // The welcome dialog can finish its animation after the close control has
        // been rendered.  Clicking the application-owned backdrop is the same
        // user-visible dismissal path and prevents a stale overlay from
        // intercepting the next search control click.
        if (!visible(driver, VISIBLE_BACKDROP).isEmpty() && driver instanceof JavascriptExecutor js) {
            js.executeScript("const b=document.querySelector('.cdk-overlay-backdrop-showing'); if (b) b.click();");
            try {
                wait.until(d -> visible(d, VISIBLE_BACKDROP).isEmpty());
            } catch (RuntimeException ignored) {
                // The caller's interaction will fail closed if the application
                // does not dismiss its own overlay.
            }
        }
        visible(driver, COOKIE_DISMISS).stream().findFirst().ifPresent(WebElement::click);
    }

    private static List<WebElement> visible(WebDriver driver, By locator) {
        return driver.findElements(locator).stream().filter(WebElement::isDisplayed).toList();
    }

    private static void sleepBriefly() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while dismissing Juice Shop overlay", interrupted);
        }
    }
}
