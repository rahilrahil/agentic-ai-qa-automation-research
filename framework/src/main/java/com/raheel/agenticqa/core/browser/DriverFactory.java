package com.raheel.agenticqa.core.browser;

import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.model.BrowserType;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.util.List;

/** Creates browsers from the shared runtime configuration used by every test condition. */
public final class DriverFactory {

    public WebDriver create(FrameworkConfig.RuntimeConfig runtime) {
        if (runtime.browser() != BrowserType.CHROME) {
            throw new IllegalArgumentException("Unsupported browser: " + runtime.browser());
        }
        // WebDriverManager is the single driver-resolution mechanism for every run. Keeping
        // resolution here prevents individual scenarios from silently selecting another driver.
        WebDriverManager.chromedriver().setup();
        WebDriver driver = new ChromeDriver(chromeOptions(runtime));
        try {
            EnvironmentManifest.load().verify(((org.openqa.selenium.remote.RemoteWebDriver) driver).getCapabilities());
        } catch (RuntimeException exception) {
            driver.quit();
            throw exception;
        }
        if (runtime.maximize()) {
            // Deliberately explicit: maximize is an opt-in visible-browser mode.
            driver.manage().window().maximize();
        }
        return driver;
    }

    ChromeOptions chromeOptions(FrameworkConfig.RuntimeConfig runtime) {
        ChromeOptions options = new ChromeOptions();
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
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

