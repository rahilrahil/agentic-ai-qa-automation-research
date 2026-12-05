package com.raheel.agenticqa.applications.orangehrm.recovery;

import com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/** Bounded readiness retry for the approved OrangeHRM login timing candidate. */
public final class OrangeHrmTimingRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-ORANGEHRM-TIMING-LOGIN-001";
    private final WebDriver driver;
    private final int timeoutSeconds;

    public OrangeHrmTimingRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.TIMING) {
            throw new IllegalArgumentException("OrangeHRM timing callback accepts TIMING only");
        }
        if (!"login readiness".equalsIgnoreCase(target)) {
            throw new IllegalArgumentException("Unexpected OrangeHRM timing target: " + target);
        }
        if (!new OrangeHrmLoginPage(driver, timeoutSeconds).isReady()) {
            throw new IllegalStateException("OrangeHRM login page did not become ready");
        }
    }
}
