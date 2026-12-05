package com.raheel.agenticqa.applications.orangehrm.workflows;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage;
import com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage;
import com.raheel.agenticqa.applications.orangehrm.components.MainNavigationComponent;
import com.raheel.agenticqa.applications.orangehrm.components.UserMenuComponent;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.openqa.selenium.WebDriver;

/** Baseline workflow used by shared smoke steps; research assertions remain outside the adapter. */
public final class OrangeHrmAdapter implements ApplicationAdapter {
    @Override
    public ApplicationUnderTest application() {
        return ApplicationUnderTest.ORANGE_HRM;
    }

    @Override
    public void openBaseline(WebDriver driver, FrameworkConfig config) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new OrangeHrmLoginPage(driver, config.runtime().readinessTimeoutSeconds()).open(app.baseUrl());
    }

    @Override
    public boolean baselineIsReady(WebDriver driver, FrameworkConfig config) {
        return new OrangeHrmLoginPage(driver, config.runtime().standardTimeoutSeconds()).isReady();
    }

    @Override
    public void login(WebDriver driver, FrameworkConfig config, Credentials credentials) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new OrangeHrmLoginPage(driver, config.runtime().readinessTimeoutSeconds())
                .open(app.baseUrl())
                .loginAs(credentials.username(), credentials.password());
    }

    @Override
    public boolean authenticatedSessionIsReady(WebDriver driver, FrameworkConfig config) {
        int timeout = config.runtime().standardTimeoutSeconds();
        return new MainNavigationComponent(driver, timeout).isVisible()
                && new UserMenuComponent(driver, timeout).isVisible();
    }

    @Override
    public void performBasicFlow(WebDriver driver, FrameworkConfig config) {
        new MainNavigationComponent(driver, config.runtime().standardTimeoutSeconds()).openEmployeeList();
    }

    @Override
    public boolean basicFlowSucceeded(WebDriver driver, FrameworkConfig config) {
        return new EmployeeListPage(driver, config.runtime().standardTimeoutSeconds()).pageIsReady();
    }

    @Override
    public void logout(WebDriver driver, FrameworkConfig config) {
        new UserMenuComponent(driver, config.runtime().standardTimeoutSeconds()).logout();
    }

    @Override
    public boolean loggedOutSessionIsReady(WebDriver driver, FrameworkConfig config) {
        return new OrangeHrmLoginPage(driver, config.runtime().standardTimeoutSeconds()).isReady();
    }
}
