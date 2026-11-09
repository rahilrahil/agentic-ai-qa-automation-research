package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Owns one browser per execution thread and guarantees cleanup after failed scenarios. */
public final class DriverManager {
    private final ThreadLocal<WebDriver> drivers = new ThreadLocal<>();
    private final DriverFactory factory;

    public DriverManager() {
        this(new DriverFactory());
    }

    DriverManager(DriverFactory factory) {
        this.factory = factory;
    }

    public WebDriver start(FrameworkConfig.RuntimeConfig runtime) {
        if (drivers.get() != null) {
            throw new IllegalStateException("A browser is already active on this thread");
        }
        WebDriver driver = factory.create(runtime);
        drivers.set(driver);
        return driver;
    }

    public WebDriver current() {
        WebDriver driver = drivers.get();
        if (driver == null) {
            throw new IllegalStateException("No browser is active on this thread");
        }
        return driver;
    }

    public Path captureScreenshot(Path directory, String fileName) {
        WebDriver driver = current();
        if (!(driver instanceof TakesScreenshot screenshotDriver)) {
            throw new IllegalStateException("Active browser does not support screenshots");
        }
        try {
            Files.createDirectories(directory);
            Path destination = directory.resolve(safeFileName(fileName) + ".png");
            Files.copy(screenshotDriver.getScreenshotAs(OutputType.FILE).toPath(), destination,
                    StandardCopyOption.REPLACE_EXISTING);
            return destination;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to capture failure screenshot", exception);
        }
    }

    public void quit() {
        WebDriver driver = drivers.get();
        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            // Removing the ThreadLocal is essential when Maven reuses worker threads across scenarios.
            drivers.remove();
        }
    }

    private String safeFileName(String value) {
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}

