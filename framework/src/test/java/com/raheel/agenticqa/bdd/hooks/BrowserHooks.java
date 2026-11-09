package com.raheel.agenticqa.bdd.hooks;

import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.context.ScenarioContext;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

import java.nio.file.Path;

/** Owns UI scenario setup and cleanup; feature steps remain focused on user-visible behavior. */
public final class BrowserHooks {
    private final DriverManager drivers;
    private final ScenarioContext context;
    private FrameworkConfig config;

    public BrowserHooks(DriverManager drivers, ScenarioContext context) {
        this.drivers = drivers;
        this.context = context;
    }

    @Before("@ui")
    public void startBrowser() {
        config = new ConfigLoader().load();
        drivers.start(config.runtime());
    }

    @After("@ui")
    public void stopBrowser(Scenario scenario) {
        try {
            if (scenario.isFailed() && config != null) {
                drivers.captureScreenshot(Path.of(config.runtime().screenshotDirectory()), scenario.getName());
            }
        } finally {
            drivers.quit();
            context.clear();
        }
    }
}

