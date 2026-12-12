package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.config.FrameworkConfig;
import java.nio.file.Path;
import org.openqa.selenium.WebDriver;

/**
 * Everything a scenario may use for one run. The browser talks to {@code browserBaseUrl} (which can be
 * a fault proxy); the independent oracle must use {@code directBaseUrl} and {@link IndependentChannel},
 * never the browser, so that the oracle and the flow under test do not share a failure path.
 */
public record ScenarioContext(WebDriver driver,
                              String browserBaseUrl,
                              String directBaseUrl,
                              FrameworkConfig.ApplicationConfig application,
                              int timeoutSeconds,
                              IndependentChannel channel,
                              Path evidenceDirectory) { }
