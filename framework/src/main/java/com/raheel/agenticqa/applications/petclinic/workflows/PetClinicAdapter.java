package com.raheel.agenticqa.applications.petclinic.workflows;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.petclinic.pages.PetClinicHomePage;
import com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerSearchPage;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.openqa.selenium.WebDriver;

/**
 * Spring PetClinic adapter. PetClinic has no authentication, so login and logout
 * are implemented as home-page navigations. The basic flow exercises owner search,
 * the application's primary navigable function.
 */
public final class PetClinicAdapter implements ApplicationAdapter {

    @Override
    public ApplicationUnderTest application() {
        return ApplicationUnderTest.SPRING_PET_CLINIC;
    }

    @Override
    public void openBaseline(WebDriver driver, FrameworkConfig config) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new PetClinicHomePage(driver, config.runtime().readinessTimeoutSeconds()).open(app.baseUrl());
    }

    @Override
    public boolean baselineIsReady(WebDriver driver, FrameworkConfig config) {
        return new PetClinicHomePage(driver, config.runtime().standardTimeoutSeconds()).isReady();
    }

    @Override
    public void login(WebDriver driver, FrameworkConfig config, Credentials credentials) {
        // PetClinic has no authentication; navigate to home to establish a clean session state.
        openBaseline(driver, config);
    }

    @Override
    public boolean authenticatedSessionIsReady(WebDriver driver, FrameworkConfig config) {
        // No authentication in PetClinic; home page readiness serves as the session check.
        return baselineIsReady(driver, config);
    }

    @Override
    public void performBasicFlow(WebDriver driver, FrameworkConfig config) {
        FrameworkConfig.ApplicationConfig app = config.application(application());
        new PetClinicOwnerSearchPage(driver, config.runtime().readinessTimeoutSeconds())
                .open(app.baseUrl())
                .searchAll();
    }

    @Override
    public boolean basicFlowSucceeded(WebDriver driver, FrameworkConfig config) {
        return new PetClinicOwnerSearchPage(driver, config.runtime().standardTimeoutSeconds())
                .hasOwnerResults();
    }

    @Override
    public void logout(WebDriver driver, FrameworkConfig config) {
        // PetClinic has no authentication; navigate to home as a clean session teardown.
        openBaseline(driver, config);
    }

    @Override
    public boolean loggedOutSessionIsReady(WebDriver driver, FrameworkConfig config) {
        // No logout concept; treat home page readiness as the post-flow state check.
        return baselineIsReady(driver, config);
    }
}
