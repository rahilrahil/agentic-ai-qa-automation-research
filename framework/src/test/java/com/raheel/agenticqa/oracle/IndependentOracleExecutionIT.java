package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.applications.orangehrm.components.MainNavigationComponent;
import com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage;
import com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.core.model.ImplementationStatus;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Executes the concrete Juice Shop and service-health oracle callbacks against local apps. */
class IndependentOracleExecutionIT {
    @Test
    void orangeDashboardAndEmployeeListOraclesObserveTheLocalBaseline() {
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            var driver = drivers.current();
            var app = config.applications().orangeHrm();
            int timeout = config.runtime().standardTimeoutSeconds();
            new OrangeHrmLoginPage(driver, timeout).open(app.baseUrl()).loginAs(app.username(), app.password());
            var registry = WebDriverIndependentOracleFactory.forCurrentBrowser(driver, config);
            new MainNavigationComponent(driver, timeout).isVisible();
            assertEquals(OracleOutcome.PASS,
                    registry.verify(orangeScenario("PILOT-ORANGEHRM-BASELINE-DASHBOARD-001")).outcome());
            new MainNavigationComponent(driver, timeout).openEmployeeList();
            new EmployeeListPage(driver, timeout).pageIsReady();
            assertEquals(OracleOutcome.PASS,
                    registry.verify(orangeScenario("PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001")).outcome());
        } finally {
            drivers.quit();
        }
    }

    @Test
    void juiceSearchAndServiceHealthOraclesReturnIndependentResults() {
        FrameworkConfig config = new ConfigLoader().load();
        DriverManager drivers = new DriverManager();
        try {
            drivers.start(config.runtime());
            IndependentOracleRegistry registry = WebDriverIndependentOracleFactory
                    .forCurrentBrowser(drivers.current(), config);
            ScenarioDefinition search = scenario("PILOT-JUICESHOP-BASELINE-SEARCH-APPLE-001");
            ScenarioDefinition health = scenario("PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001");
            assertEquals(OracleOutcome.PASS, registry.verify(health).outcome());
            drivers.current().get(config.applications().juiceShop().baseUrl());
            // The oracle test starts from the application-owned search route so
            // the optional welcome overlay cannot intercept a navigation control.
            new com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage(
                    drivers.current(), config.runtime().standardTimeoutSeconds()).open(
                    config.applications().juiceShop().baseUrl());
            drivers.current().get(config.applications().juiceShop().baseUrl() + "#/search?q=Apple");
            assertEquals(OracleOutcome.PASS, registry.verify(search).outcome());
        } finally {
            drivers.quit();
        }
    }

    private ScenarioDefinition scenario(String id) {
        return new ScenarioDefinition(id, ApplicationUnderTest.JUICE_SHOP, DatasetGroup.PILOT,
                FailureCategory.GENUINE_REGRESSION, id, List.of("local app"),
                new IntendedAction("search", "Apple", "observe result"), "expected", "independent",
                List.of("reset"), Map.of("dom", true), false, ImplementationStatus.READY_FOR_PILOT);
    }

    private ScenarioDefinition orangeScenario(String id) {
        return new ScenarioDefinition(id, ApplicationUnderTest.ORANGE_HRM, DatasetGroup.PILOT,
                FailureCategory.GENUINE_REGRESSION, id, List.of("local app"),
                new IntendedAction("inspect", "OrangeHRM", "observe result"), "expected", "independent",
                List.of("reset"), Map.of("dom", true), false, ImplementationStatus.READY_FOR_PILOT);
    }
}
