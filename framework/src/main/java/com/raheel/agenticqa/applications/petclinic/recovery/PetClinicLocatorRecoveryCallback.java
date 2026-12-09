package com.raheel.agenticqa.applications.petclinic.recovery;

import com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * Approved callback for the PetClinic owner-search locator candidate.
 * <p>
 * The LOCATOR fault changes the Find Owner button class from {@code btn-primary} to
 * {@code btn-secondary}, breaking {@code button[type='submit'].btn-primary}.  The
 * approved alternate path bypasses the broken button locator entirely by navigating
 * directly to the form's GET action URL ({@code /owners?lastName=}), which returns
 * the full owner list without requiring a button click.
 */
public final class PetClinicLocatorRecoveryCallback implements BoundedRecoveryExecutor.RecoveryAction {
    public static final String SCENARIO_ID = "PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001";
    public static final String TARGET_QUERY = "owner search table";

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicLocatorRecoveryCallback(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public void apply(BoundedRecoveryExecutor.RecoveryType type, String target, Duration wait) {
        if (type != BoundedRecoveryExecutor.RecoveryType.LOCATOR) {
            throw new IllegalArgumentException("PetClinic locator callback accepts LOCATOR only");
        }
        if (!TARGET_QUERY.equals(target)) {
            throw new IllegalArgumentException("Unexpected recovery target: " + target);
        }
        // The fault changes btn-primary → btn-secondary so the normal locator cannot find
        // the button. Approved alternate: use the form's GET action URL directly, which
        // returns the full owner list without any button interaction.
        String baseUrl = driver.getCurrentUrl().replaceAll("(https?://[^/]+).*", "$1");
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners?lastName=");
        if (!new PetClinicOwnerListPage(driver, timeoutSeconds).hasOwnerRows()) {
            throw new IllegalStateException("PetClinic owner list was not ready after locator recovery");
        }
    }
}
