package com.raheel.agenticqa.applications.petclinic;

import com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerSearchPage;
import com.raheel.agenticqa.applications.petclinic.recovery.PetClinicLocatorRecoveryCallback;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.recovery.RecoveryActionRegistry;
import com.raheel.agenticqa.recovery.RecoveryRequest;
import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.RiskFactor;
import com.raheel.agenticqa.safety.SafetyDecision;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes the approved PetClinic owner-search locator variant and its single bounded
 * recovery callback.
 *
 * <p>Requires PETCLINIC-LOCATOR-OWNER-SEARCH-001.patch to be applied and PetClinic
 * running on port 8090 so the baseline locator on the submit button fails. Skipped by
 * default in the standard test run; execute manually during locator-fault validation.
 */
class PetClinicLocatorRecoveryIT {
    @Test
    void locatorFaultRecoversWithRegisteredVariant() {
        FrameworkConfig config = new ConfigLoader().load();
        String baseUrl = config.application(ApplicationUnderTest.SPRING_PET_CLINIC).baseUrl();
        int timeout = config.runtime().standardTimeoutSeconds();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            PetClinicOwnerSearchPage page = new PetClinicOwnerSearchPage(drivers.current(), timeout)
                    .open(baseUrl);

            // With the locator fault patch active the submit button selector no longer
            // matches, so the search is expected to fail (TimeoutException or empty result).

            Map<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
            for (RiskFactor factor : RiskFactor.values()) scores.put(factor, 0);
            RiskAssessment risk = new RiskAssessment(scores, 0, RiskAssessment.RiskBand.LOW,
                    true, "Controlled PetClinic locator variant has complete evidence");
            SafetyDecision decision = new SafetyDecision(true, "test-approved",
                    "Controlled PetClinic pilot recovery");
            RecoveryActionRegistry registry = new RecoveryActionRegistry(Map.of(
                    PetClinicLocatorRecoveryCallback.SCENARIO_ID,
                    new PetClinicLocatorRecoveryCallback(drivers.current(), timeout)));
            var result = registry.execute(PetClinicLocatorRecoveryCallback.SCENARIO_ID,
                    new RecoveryRequest("LOCATOR", "owner search table",
                            "Approved PetClinic owner-search locator retry", Duration.ZERO),
                    decision, risk);

            assertTrue(result.executed(), result.explanation());
            assertTrue(new PetClinicOwnerSearchPage(drivers.current(), timeout)
                    .open(baseUrl).hasOwnerResults(),
                    "PetClinic owner-search must return rows after locator recovery");
        } finally {
            drivers.quit();
        }
    }
}
