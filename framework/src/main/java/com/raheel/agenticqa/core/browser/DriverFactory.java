package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.BrowserType;
import com.raheel.agenticqa.evidence.EvidenceContext;
import com.raheel.agenticqa.evidence.EvidenceWebDriverListener;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.Command;
import org.openqa.selenium.remote.DriverCommand;
import org.openqa.selenium.remote.HttpCommandExecutor;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.Response;
import org.openqa.selenium.remote.http.ClientConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;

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
        WebDriver rawDriver = createDriver(runtime);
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

    // Windows 11 build 28000: AF_UNIX (PipeImpl wakeup) is broken — JdkHttpClient cannot
    // construct a Selector. UrlConnectionHttpClient bypasses NIO entirely. Revert when fixed.
    private WebDriver createDriver(FrameworkConfig.RuntimeConfig runtime) {
        try {
            ChromeDriverService service = ChromeDriverService.createDefaultService();
            service.start();
            HttpCommandExecutor executor = new HttpCommandExecutor(
                    Collections.emptyMap(),
                    service.getUrl(),
                    new UrlConnectionHttpClient.Factory()) {
                @Override
                public Response execute(Command command) throws IOException {
                    Response response = super.execute(command);
                    if (DriverCommand.QUIT.equals(command.getName())) {
                        try {
                            service.stop();
                        } catch (Exception e) {
                            // ChromeDriver's HTTP server did not become unavailable within the
                            // polling window (Windows AF_UNIX / NIO timing issue under load).
                            // The next drivers.start() creates a completely fresh service on a
                            // new port; the lingering ChromeDriver process exits on its own once
                            // its Chrome child terminates or the JVM shuts down.
                        }
                    }
                    return response;
                }
            };
            return new RemoteWebDriver(executor, chromeOptions(runtime));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start ChromeDriverService", e);
        }
    }

    ChromeOptions chromeOptions(FrameworkConfig.RuntimeConfig runtime) {
        ChromeOptions options = new ChromeOptions();
        configureChromeBinary(options, System.getenv("RESEARCH_CHROME_BINARY"));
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

    static void configureChromeBinary(ChromeOptions options, String configuredBinary) {
        if (configuredBinary == null || configuredBinary.isBlank()) {
            return;
        }
        Path binary = Path.of(configuredBinary).toAbsolutePath().normalize();
        if (!Files.isRegularFile(binary)) {
            throw new IllegalArgumentException("Configured Chrome binary does not exist: " + binary);
        }
        // Pinning the browser executable prevents an auto-updated system Chrome from
        // silently changing the frozen browser version between comparison runs.
        options.setBinary(binary.toString());
    }
}

