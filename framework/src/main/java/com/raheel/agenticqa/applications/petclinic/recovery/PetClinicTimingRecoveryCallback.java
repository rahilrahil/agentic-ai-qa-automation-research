package com.raheel.agenticqa.applications.petclinic.recovery;

import com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * Bounded readiness retry for the approved PetClinic owner-search timing candidate.
 * <p>
 * The TIMING fault uses a sessionStorage flag: the first page load removes the
 * {@code #owners} table for 8 seconds; the flag is set so a subsequent navigation
 * to the same URL skips the removal and renders the table immediately.  The approved
 * recovery navigates directly to the form's GET action URL ({@code /owners?lastName=})
 * — the sessionStorage flag is already set from the initial failed load, so the
 * table is not removed again and {@link PetClinicOwnerListPage#hasOwnerRows()} passes.
 */
public final class PetClinicTimingRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-PETCLINIC-TIMING-OWNER-SEARCH-001";

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicTimingRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.TIMING) {
            throw new IllegalArgumentException("PetClinic timing callback accepts TIMING only");
        }
        if (!"owner search readiness".equalsIgnoreCase(target)) {
            throw new IllegalArgumentException("Unexpected PetClinic timing target: " + target);
        }
        // Navigate directly to the results URL. The sessionStorage flag set during the
        // initial failed load prevents the JS delay from firing a second time, so the
        // owner table is immediately present on this navigation.
        String baseUrl = driver.getCurrentUrl().replaceAll("(https?://[^/]+).*", "$1");
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners?lastName=");
        if (!new PetClinicOwnerListPage(driver, timeoutSeconds).hasOwnerRows()) {
            throw new IllegalStateException("PetClinic owner-search was not ready after timing recovery reload");
        }
    }
}
