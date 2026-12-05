package com.raheel.agenticqa.recovery;

import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.orangehrm.components.MainNavigationComponent;
import com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage;
import com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.openqa.selenium.TimeoutException;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.safety.RiskAssessment;
import com.raheel.agenticqa.safety.RiskFactor;
import com.raheel.agenticqa.safety.SafetyDecision;
import com.raheel.agenticqa.experiments.CandidateThresholdMode;
import com.raheel.agenticqa.applications.juiceshop.components.ProductSearchComponent;
import com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopLocatorRecoveryCallback;
import com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopTimingRecoveryCallback;
import com.raheel.agenticqa.applications.orangehrm.recovery.OrangeHrmLocatorRecoveryCallback;
import com.raheel.agenticqa.applications.orangehrm.recovery.OrangeHrmTimingRecoveryCallback;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;

/** Executes the registered OrangeHRM and Juice Shop timing/locator recovery callbacks. */
@EnabledIfSystemProperty(named = "fault.recovery", matches = "true")
class ApplicationRecoveryCallbacksIT {
    @Test
    void orangeLocatorRecoveryAndTimingCallbackExecute() {
        enableCandidateThresholdMode();
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            var driver = drivers.current();
            int timeout = config.runtime().standardTimeoutSeconds();
            var app = config.applications().orangeHrm();
            new OrangeHrmLoginPage(driver, timeout).open(app.baseUrl())
                    .loginAs(app.username(), app.password());
            new MainNavigationComponent(driver, timeout).openEmployeeList();
            assertThrows(TimeoutException.class, () -> new EmployeeListPage(driver, timeout).isReady());
            var registry = ApplicationRecoveryActionFactory.forCurrentBrowser(driver, timeout);
            assertDoesNotThrow(() -> registry.execute("PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001",
                    new RecoveryRequest("LOCATOR", "employee table", "approved variant"), permit(), risk()));
        } finally { drivers.quit(); }
    }

    @Test
    void orangeTimingCallbackExecutesOnReadyLoginPage() {
        enableCandidateThresholdMode();
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            var driver = drivers.current();
            int timeout = config.runtime().standardTimeoutSeconds();
            var app = config.applications().orangeHrm();
            new OrangeHrmLoginPage(driver, timeout).open(app.baseUrl());
            var registry = ApplicationRecoveryActionFactory.forCurrentBrowser(driver, timeout);
            assertDoesNotThrow(() -> registry.execute("PILOT-ORANGEHRM-TIMING-LOGIN-001",
                    new RecoveryRequest("TIMING", "login readiness", "approved readiness retry", Duration.ZERO), permit(), risk()));
        } finally { drivers.quit(); }
    }

    @Test
    void juiceTimingCallbackExecutesOnReadyApplication() {
        enableCandidateThresholdMode();
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            var driver = drivers.current();
            int timeout = config.runtime().standardTimeoutSeconds();
            new JuiceShopHomePage(driver, timeout).open(config.applications().juiceShop().baseUrl());
            var registry = ApplicationRecoveryActionFactory.forCurrentBrowser(driver, timeout);
            assertDoesNotThrow(() -> registry.execute("PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001",
                    new RecoveryRequest("TIMING", "Apple results", "approved readiness retry", Duration.ZERO), permit(), risk()));
        } finally { drivers.quit(); }
    }

    @Test
    void juiceLocatorCallbackExecutesOnReadyApplication() {
        enableCandidateThresholdMode();
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            var driver = drivers.current();
            int timeout = config.runtime().standardTimeoutSeconds();
            new JuiceShopHomePage(driver, timeout).open(config.applications().juiceShop().baseUrl());
            var registry = ApplicationRecoveryActionFactory.forCurrentBrowser(driver, timeout);
            var result = registry.execute(JuiceShopLocatorRecoveryCallback.SCENARIO_ID,
                    new RecoveryRequest("LOCATOR", "Apple", "approved locator retry"), permit(), risk());
            assertThat(result.executed()).isTrue();
            // Original assertion: the approved search control can complete the Apple search.
            new ProductSearchComponent(driver, timeout).searchFor("Apple", JuiceShopLocatorRecoveryCallback.APPROVED_VARIANT);
            assertThat(new JuiceShopHomePage(driver, timeout).isReady()).isTrue();
            // Reset verification: returning to the baseline page succeeds on the same session.
            new JuiceShopHomePage(driver, timeout).open(config.applications().juiceShop().baseUrl());
            assertThat(new JuiceShopHomePage(driver, timeout).isReady()).isTrue();
        } finally { drivers.quit(); }
    }

    private void enableCandidateThresholdMode() {
        System.setProperty("pilot.thresholdMeasurement", "true");
        System.setProperty("pilot.thresholdCandidate", "60");
        System.setProperty("pilot.dataset", "development");
        CandidateThresholdMode mode = CandidateThresholdMode.fromSystemProperties();
        assertThat(mode.thresholdIsProvisionallyActive()).isTrue();
        assertThat(mode.thresholdPercent()).isEqualTo(60);
    }

    private SafetyDecision permit() { return new SafetyDecision(true, "test-approved", "controlled callback execution"); }

    private RiskAssessment risk() {
        Map<RiskFactor, Integer> scores = new EnumMap<>(RiskFactor.class);
        for (RiskFactor factor : RiskFactor.values()) scores.put(factor, 0);
        return new RiskAssessment(scores, 0, RiskAssessment.RiskBand.LOW, true, "controlled evidence");
    }
}
