package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.BrowserType;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.chrome.ChromeOptions;

import static org.assertj.core.api.Assertions.assertThat;

class DriverFactoryTest {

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

}

