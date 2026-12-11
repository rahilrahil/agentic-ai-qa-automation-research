package com.raheel.agenticqa.evidence;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.logging.LogType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Captures the permitted page snapshot without changing browser state. */
public final class BrowserEvidenceCapture {
    public Path captureDom(WebDriver driver, Path directory) {
        return captureDom(driver, directory, "dom.html");
    }

    public Path captureDom(WebDriver driver, Path directory, String fileName) {
        Objects.requireNonNull(driver, "driver is required");
        Objects.requireNonNull(directory, "directory is required");
        Objects.requireNonNull(fileName, "fileName is required");
        if (!fileName.matches("[A-Za-z0-9._-]+\\.html")) {
            throw new IllegalArgumentException("DOM evidence file name must be a simple HTML file name");
        }
        try {
            Files.createDirectories(directory);
            Path output = directory.resolve(fileName);
            Files.writeString(output, EvidenceSanitizer.sanitize(driver.getPageSource()), StandardCharsets.UTF_8);
            return output;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write DOM evidence", exception);
        }
    }

    /** Saves the current browser viewport at the decision boundary so the model receives the same state. */
    public Path captureScreenshot(WebDriver driver, Path directory) {
        Objects.requireNonNull(driver, "driver is required");
        Objects.requireNonNull(directory, "directory is required");
        try {
            Files.createDirectories(directory);
            Path output = directory.resolve("screenshot-diagnosis.png");
            if (!(driver instanceof TakesScreenshot screenshotDriver)) {
                throw new IllegalStateException("The active browser does not support screenshots");
            }
            Files.write(output, screenshotDriver.getScreenshotAs(OutputType.BYTES));
            return output;
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Unable to write diagnosis screenshot", exception);
        }
    }

    public String currentUrl(WebDriver driver) {
        try { return EvidenceSanitizer.sanitize(driver.getCurrentUrl()); }
        catch (RuntimeException exception) { return "[UNAVAILABLE]"; }
    }

    public String title(WebDriver driver) {
        try { return EvidenceSanitizer.sanitize(driver.getTitle()); }
        catch (RuntimeException exception) { return "[UNAVAILABLE]"; }
    }

    public Path captureConsole(WebDriver driver, Path directory) {
        try {
            Files.createDirectories(directory);
            Path output = directory.resolve("browser-console.log");
            StringBuilder content = new StringBuilder();
            driver.manage().logs().get(LogType.BROWSER).forEach(entry -> content.append(entry).append(System.lineSeparator()));
            Files.writeString(output, EvidenceSanitizer.sanitize(content.toString()), StandardCharsets.UTF_8);
            return output;
        } catch (RuntimeException | IOException exception) {
            return null;
        }
    }
}
