package com.raheel.agenticqa.applications.juiceshop.recovery;

import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/** Bounded readiness retry for the approved Juice Shop Apple-search timing candidate. */
public final class JuiceShopTimingRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001";
    private final WebDriver driver;
    private final int timeoutSeconds;

    public JuiceShopTimingRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.TIMING) {
            throw new IllegalArgumentException("Juice Shop timing callback accepts TIMING only");
        }
        if (!"Apple results".equalsIgnoreCase(target)) {
            throw new IllegalArgumentException("Unexpected Juice Shop timing target: " + target);
        }
        if (!new JuiceShopHomePage(driver, timeoutSeconds).isReady()) {
            throw new IllegalStateException("Juice Shop home was not ready after bounded wait");
        }
    }
}
