package com.raheel.agenticqa.applications.orangehrm.recovery;

import com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/** Approved OrangeHRM employee-list locator-drift recovery callback. */
public final class OrangeHrmLocatorRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001";
    public static final By APPROVED_VARIANT = By.cssSelector(".orangehrm-employee-grid");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public OrangeHrmLocatorRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.LOCATOR) {
            throw new IllegalArgumentException("OrangeHRM locator callback accepts LOCATOR only");
        }
        if (!"employee table".equalsIgnoreCase(target)) {
            throw new IllegalArgumentException("Unexpected OrangeHRM recovery target: " + target);
        }
        if (!new EmployeeListPage(driver, timeoutSeconds).isReady(APPROVED_VARIANT)) {
            throw new IllegalStateException("Approved OrangeHRM employee-list variant was not ready");
        }
    }
}
