package com.raheel.agenticqa.applications.juiceshop.workflows;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopLoginPage;
import com.raheel.agenticqa.applications.juiceshop.components.AccountMenuComponent;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.openqa.selenium.WebDriver;

/** Baseline workflow for the shared UI smoke suite. */
public final class JuiceShopAdapter implements ApplicationAdapter {
    private static final String BASIC_SEARCH_TERM = "Apple";

    @Override
    public ApplicationUnderTest application() {
        return ApplicationUnderTest.JUICE_SHOP;
    }

    @Override
    public void openBaseline(WebDriver driver, FrameworkConfig config) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new JuiceShopHomePage(driver, config.runtime().readinessTimeoutSeconds()).open(app.baseUrl());
    }

    @Override
    public boolean baselineIsReady(WebDriver driver, FrameworkConfig config) {
        JuiceShopHomePage page = new JuiceShopHomePage(driver, config.runtime().standardTimeoutSeconds());
        return page.isReady() && page.productGrid().visibleProductCount() > 0;
    }

    @Override
    public void login(WebDriver driver, FrameworkConfig config, Credentials credentials) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new JuiceShopLoginPage(driver, config.runtime().readinessTimeoutSeconds())
                .open(app.baseUrl())
                .loginAs(credentials.username(), credentials.password());
    }

    @Override
    public boolean authenticatedSessionIsReady(WebDriver driver, FrameworkConfig config) {
        return new AccountMenuComponent(driver, config.runtime().standardTimeoutSeconds()).isLoggedIn();
    }

    @Override
    public void performBasicFlow(WebDriver driver, FrameworkConfig config) {
        new JuiceShopHomePage(driver, config.runtime().standardTimeoutSeconds())
                .productSearch()
                .searchFor(BASIC_SEARCH_TERM);
    }

    @Override
    public boolean basicFlowSucceeded(WebDriver driver, FrameworkConfig config) {
        return new JuiceShopHomePage(driver, config.runtime().standardTimeoutSeconds())
                .productGrid()
                .containsVisibleProductNamed(BASIC_SEARCH_TERM);
    }

    @Override
    public void logout(WebDriver driver, FrameworkConfig config) {
        new AccountMenuComponent(driver, config.runtime().standardTimeoutSeconds()).logout();
    }

    @Override
    public boolean loggedOutSessionIsReady(WebDriver driver, FrameworkConfig config) {
        return new AccountMenuComponent(driver, config.runtime().standardTimeoutSeconds()).isLoggedOut();
    }
}
