package com.raheel.agenticqa.applications.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.ProductSearchComponent;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopLocatorRecoveryCallback;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.recovery.BoundedRecoveryExecutor;
import com.raheel.agenticqa.recovery.RecoveryActionRegistry;
import com.raheel.agenticqa.recovery.RecoveryRequest;
import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.RiskFactor;
import com.raheel.agenticqa.safety.SafetyDecision;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.TimeoutException;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Executes the approved Juice Shop locator variant and its single bounded recovery callback. */
class JuiceShopLocatorRecoveryIT {
    @Test
    void locatorFaultFailsBaselineThenRecoversWithRegisteredVariant() {
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            new JuiceShopHomePage(drivers.current(), config.runtime().standardTimeoutSeconds())
                    .open(config.applications().juiceShop().baseUrl());
            ProductSearchComponent search = new ProductSearchComponent(
                    drivers.current(), config.runtime().standardTimeoutSeconds());

            assertThrows(TimeoutException.class, () -> search.searchFor("Apple"),
                    "The committed locator variant must fail the baseline locator");

            Map<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
            for (RiskFactor factor : RiskFactor.values()) scores.put(factor, 0);
            RiskAssessment risk = new RiskAssessment(scores, 0, RiskAssessment.RiskBand.LOW,
                    true, "Controlled locator variant has complete evidence");
            SafetyDecision decision = new SafetyDecision(true, "test-approved", "Controlled pilot recovery");
            RecoveryActionRegistry registry = new RecoveryActionRegistry(Map.of(
                    JuiceShopLocatorRecoveryCallback.SCENARIO_ID,
                    new JuiceShopLocatorRecoveryCallback(drivers.current(), config.runtime().standardTimeoutSeconds())));
            var result = registry.execute(JuiceShopLocatorRecoveryCallback.SCENARIO_ID,
                    new RecoveryRequest("LOCATOR", "Apple", "Approved alternate locator variant", Duration.ZERO),
                    decision, risk);

            assertTrue(result.executed(), result.explanation());
            assertTrue(new JuiceShopHomePage(drivers.current(), config.runtime().standardTimeoutSeconds())
                    .productGrid().containsVisibleProductNamed("Apple Juice (1000ml)"));
        } finally {
            drivers.quit();
        }
    }
}
