package com.raheel.agenticqa.applications.juiceshop.recovery;

import com.raheel.agenticqa.applications.juiceshop.components.ProductSearchComponent;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Approved callback for the Juice Shop Apple-search locator candidate.
 * It changes only the search control used for the retry; it never edits source or data.
 */
public final class JuiceShopLocatorRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001";
    public static final String TARGET_QUERY = "Apple";
    public static final By APPROVED_VARIANT =
            By.cssSelector("#searchQuery button[aria-label='Open product search']");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public JuiceShopLocatorRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.LOCATOR) {
            throw new IllegalArgumentException("Juice Shop locator callback accepts LOCATOR only");
        }
        if (!TARGET_QUERY.equals(target)) {
            throw new IllegalArgumentException("Unexpected recovery target: " + target);
        }
        // The failed Apple-search flow leaves the browser on #/search?q=Apple,
        // where the navigation search control is not rendered. The approved
        // retry must return to the observed home surface before locating the
        // alternate control; it does not alter application source or data.
        if (driver.getCurrentUrl().contains("#/search")) {
            String baseUrl = driver.getCurrentUrl().split("#", 2)[0];
            driver.get(baseUrl + "#/");
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("app-root")));
        }
        new ProductSearchComponent(driver, timeoutSeconds).searchFor(target, APPROVED_VARIANT);
    }
}
