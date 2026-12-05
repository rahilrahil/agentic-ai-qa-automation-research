package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.BrowserType;
import com.raheel.agenticqa.evidence.EvidenceContext;
import com.raheel.agenticqa.evidence.EvidenceWebDriverListener;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.util.List;
import java.time.Duration;

/** Creates browsers from the shared runtime configuration used by every test condition. */
public final class DriverFactory {

    public WebDriver create(FrameworkConfig.RuntimeConfig runtime) {
        if (runtime.browser() != BrowserType.CHROME) {
            throw new IllegalArgumentException("Unsupported browser: " + runtime.browser());
        }
        // WebDriverManager is the single driver-resolution mechanism for every run. Resolve the
        // exact driver recorded in the environment manifest; automatic "latest patch" resolution
        // can otherwise silently drift and fail the reproducibility check before a browser exists.
        EnvironmentManifest manifest = EnvironmentManifest.load();
        WebDriverManager.chromedriver().driverVersion(manifest.driverVersion()).setup();
        WebDriver rawDriver = new ChromeDriver(chromeOptions(runtime));
        // Bound navigation itself by the approved readiness deadline. Without a
        // page-load timeout, a local SPA/resource that never completes its load
        // event can hang a pilot run before evidence and reset handling start.
        rawDriver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(runtime.readinessTimeoutSeconds()));
        try {
            manifest.verify(((org.openqa.selenium.remote.RemoteWebDriver) rawDriver).getCapabilities());
        } catch (RuntimeException exception) {
            rawDriver.quit();
            throw exception;
        }
        // The decorator observes browser calls for evidence; it does not change locators,
        // inputs, timing, or application behavior.
        WebDriver driver = EvidenceContext.current() == null
                ? rawDriver
                : new EventFiringDecorator<>(new EvidenceWebDriverListener()).decorate(rawDriver);
        if (runtime.maximize()) {
            // Deliberately explicit: maximize is an opt-in visible-browser mode.
            driver.manage().window().maximize();
        }
        return driver;
    }

    ChromeOptions chromeOptions(FrameworkConfig.RuntimeConfig runtime) {
        ChromeOptions options = new ChromeOptions();
        // Local Angular/Vue applications can keep subresource connections open
        // after the DOM is usable. NONE returns control immediately; the
        // application page objects enforce the approved readiness wait and
        // provide the actual DOM readiness boundary used by the experiment.
        options.setPageLoadStrategy(PageLoadStrategy.NONE);
        // Native Chrome Autofill/password prompts are outside the application under test and
        // can cover checkout controls. Disable them for deterministic, unobstructed UI runs.
        options.setExperimentalOption("prefs", java.util.Map.ofEntries(
                java.util.Map.entry("autofill.profile_enabled", false),
                java.util.Map.entry("autofill.credit_card_enabled", false),
                java.util.Map.entry("credentials_enable_service", false),
                java.util.Map.entry("profile.password_manager_enabled", false),
                java.util.Map.entry("profile.default_content_setting_values.notifications", 2),
                java.util.Map.entry("profile.default_content_setting_values.geolocation", 2),
                java.util.Map.entry("profile.default_content_setting_values.media_stream_mic", 2),
                java.util.Map.entry("profile.default_content_setting_values.media_stream_camera", 2),
                java.util.Map.entry("profile.default_content_setting_values.usb", 2),
                java.util.Map.entry("profile.default_content_setting_values.midi_sysex", 2),
                java.util.Map.entry("profile.default_content_setting_values.automatic_downloads", 2)));
        options.addArguments(List.of(
                "--disable-notifications",
                "--disable-popup-blocking"
        ));
        if (!runtime.maximize()) {
            options.addArguments("--window-size=" + runtime.windowWidth() + "," + runtime.windowHeight());
        }
        if (runtime.headless()) {
            options.addArguments("--headless=new");
        }
        return options;
    }
}

