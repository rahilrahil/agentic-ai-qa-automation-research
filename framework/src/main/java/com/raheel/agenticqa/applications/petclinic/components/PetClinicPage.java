package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page-level facts and navigation shared by every Spring PetClinic page. Navigation here waits for the
 * <em>new</em> document, because the shared driver uses the NONE page-load strategy and a stale document of
 * the previous page can otherwise satisfy a presence wait and then be replaced under the test.
 */
public final class PetClinicPage {
    private static final By HEADING = By.cssSelector("h2");
    private static final By SUCCESS_MESSAGE = By.id("success-message");
    private static final String NAVIGATION_MARKER = "data-pc-navigation";

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Navigates to {@code path} below {@code baseUrl} and returns once a new document has been committed. */
    public void open(String baseUrl, String path) {
        markCurrentDocument();
        driver.get(join(baseUrl, path));
        PetClinicWaits.until(driver, Duration.ofSeconds(timeoutSeconds), "the page to load", ignored -> isNewDocument());
    }

    /**
     * Cancels a navigation that is still waiting for the server.
     *
     * <p>Invariant: after a failed step the browser must stay in the state in which the step failed while
     * the failure is diagnosed. Without this, a delayed response would arrive during diagnosis and silently
     * repair the page, so a recovery would be measured against a different state than the one diagnosed.
     */
    public void abandonPendingNavigation() {
        try {
            ((JavascriptExecutor) driver).executeScript("window.stop();");
        } catch (RuntimeException unavailable) {
            // A browser error page has no script context; there is nothing pending to cancel.
        }
    }

    /** Text of the first level-two heading, or an empty string when the page has none. */
    public String heading() {
        List<WebElement> headings = driver.findElements(HEADING);
        return headings.isEmpty() ? "" : headings.get(0).getText().trim();
    }

    public String visibleText() {
        return driver.findElement(By.tagName("body")).getText();
    }

    /** Current URL path without query string or session suffix. */
    public String path() {
        String url = driver.getCurrentUrl();
        return url.replaceFirst("^[a-z]+://[^/]*", "").replaceFirst("[?#].*$", "").replaceFirst(";.*$", "");
    }

    /** Path the browser reaches by leaving {@code fromPath}; the current path when it has not left within {@code wait}. */
    public String pathLeaving(String fromPath, Duration wait) {
        try {
            new WebDriverWait(driver, wait).until(ignored -> !fromPath.equals(path()));
        } catch (TimeoutException stayed) {
            // Staying on the same page is a valid observation, reported by returning the unchanged path.
        }
        return path();
    }

    /** Heading of the page reached by leaving a page titled {@code previousHeading}; the current heading if unchanged in time. */
    public String headingLeaving(String previousHeading, Duration wait) {
        try {
            new WebDriverWait(driver, wait).until(ignored -> !previousHeading.equals(heading()));
        } catch (TimeoutException stayed) {
            // Same rule as pathLeaving: no change is an observation, not an error.
        }
        return heading();
    }

    /** Flash message shown after a successful form submission, or an empty string when none appears in time. */
    public String successMessage(Duration wait) {
        try {
            return new WebDriverWait(driver, wait)
                    .until(d -> d.findElements(SUCCESS_MESSAGE).stream().findFirst().orElse(null)).getText().trim();
        } catch (TimeoutException absent) {
            return "";
        }
    }

    private void markCurrentDocument() {
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "document.documentElement.setAttribute(arguments[0], '1');", NAVIGATION_MARKER);
        } catch (RuntimeException unavailable) {
            // An error page cannot carry the marker; it is replaced by any successful navigation.
        }
    }

    private boolean isNewDocument() {
        try {
            Object marked = ((JavascriptExecutor) driver).executeScript(
                    "return document.documentElement.hasAttribute(arguments[0]) ? 'old' : document.readyState;",
                    NAVIGATION_MARKER);
            return "interactive".equals(marked) || "complete".equals(marked);
        } catch (RuntimeException navigating) {
            return false;
        }
    }

    static String join(String baseUrl, String path) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        return base + (path.startsWith("/") ? path.substring(1) : path);
    }
}
