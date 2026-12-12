package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.BrowserType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DriverFactoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void appliesTheFixedWindowAndHeadlessSettingsWhenMaximizeIsDisabled() {
        FrameworkConfig.RuntimeConfig runtime = new FrameworkConfig.RuntimeConfig(
                BrowserType.CHROME, true, false, 1440, 1000, 5, 10,
                "artifacts/screenshots", "artifacts/results");

        ChromeOptions options = new DriverFactory().chromeOptions(runtime);

        assertThat(options.asMap().toString())
                .contains("--headless=new")
                .contains("--window-size=1440,1000");
    }

    @Test
    void omitsTheFixedWindowArgumentWhenMaximizeIsEnabled() {
        FrameworkConfig.RuntimeConfig runtime = new FrameworkConfig.RuntimeConfig(
                BrowserType.CHROME, false, true, 1440, 1000, 5, 10,
                "artifacts/screenshots", "artifacts/results");

        ChromeOptions options = new DriverFactory().chromeOptions(runtime);

        assertThat(options.asMap().toString()).doesNotContain("--window-size=1440,1000");
    }

    @Test
    void usesConfiguredChromeBinaryWhenPresent() throws IOException {
        Path binary = Files.createFile(temporaryDirectory.resolve("chrome.exe"));
        ChromeOptions options = new ChromeOptions();

        DriverFactory.configureChromeBinary(options, binary.toString());

        assertThat(options.asMap().get("goog:chromeOptions").toString())
                .contains(binary.toAbsolutePath().normalize().toString());
    }

    @Test
    void rejectsConfiguredChromeBinaryWhenItDoesNotExist() {
        ChromeOptions options = new ChromeOptions();
        Path missingBinary = temporaryDirectory.resolve("missing-chrome.exe");

        assertThatThrownBy(() -> DriverFactory.configureChromeBinary(options, missingBinary.toString()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Configured Chrome binary does not exist");
    }

}

