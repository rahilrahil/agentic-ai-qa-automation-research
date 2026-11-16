package com.raheel.agenticqa.applications.common;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.openqa.selenium.WebDriver;

/**
 * Application boundary used by shared Cucumber steps. It prevents shared experiment code from
 * importing individual page classes or raw application locators.
 */
public interface ApplicationAdapter {
    ApplicationUnderTest application();

    void openBaseline(WebDriver driver, FrameworkConfig config);

    boolean baselineIsReady(WebDriver driver, FrameworkConfig config);

    void login(WebDriver driver, FrameworkConfig config, Credentials credentials);

    boolean authenticatedSessionIsReady(WebDriver driver, FrameworkConfig config);

    void performBasicFlow(WebDriver driver, FrameworkConfig config);

    boolean basicFlowSucceeded(WebDriver driver, FrameworkConfig config);

    void logout(WebDriver driver, FrameworkConfig config);

    boolean loggedOutSessionIsReady(WebDriver driver, FrameworkConfig config);
}

