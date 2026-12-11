package com.raheel.agenticqa.core.browser;

import org.openqa.selenium.Capabilities;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/** Verifies that a browser session still matches the committed research environment record. */
public record EnvironmentManifest(
        String browser,
        String chromeVersion,
        String driverVersion,
        String javaRuntimeVersion,
        String javaTargetRelease,
        String seleniumVersion,
        String mavenVersion,
        String webDriverManagerVersion
) {
    public static EnvironmentManifest load() {
        Properties properties = new Properties();
        try (InputStream input = EnvironmentManifest.class.getClassLoader()
                .getResourceAsStream("environment.properties")) {
            if (input == null) {
                throw new IllegalStateException("environment.properties is missing");
            }
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load environment.properties", exception);
        }
        return new EnvironmentManifest(
                require(properties, "environment.browser"),
                require(properties, "environment.chromeVersion"),
                require(properties, "environment.driverVersion"),
                require(properties, "environment.javaRuntimeVersion"),
                require(properties, "environment.javaTargetRelease"),
                require(properties, "environment.seleniumVersion"),
                require(properties, "environment.mavenVersion"),
                require(properties, "environment.webDriverManagerVersion"));
    }

    /** Captures observed toolchain versions without turning the Java runtime into a hard-stop. */
    public RuntimeSnapshot snapshot(Capabilities capabilities) {
        return snapshot(capabilities, System.getProperty("java.runtime.version", "UNKNOWN"));
    }

    public RuntimeSnapshot snapshot(Capabilities capabilities, String observedJavaRuntimeVersion) {
        Objects.requireNonNull(capabilities, "capabilities are required");
        Objects.requireNonNull(observedJavaRuntimeVersion, "observed Java runtime version is required");
        return new RuntimeSnapshot(
                observedJavaRuntimeVersion,
                javaRuntimeVersion,
                javaTargetRelease,
                capabilities.getBrowserVersion(),
                resolvedDriverVersion(capabilities),
                seleniumVersion,
                mavenVersion,
                webDriverManagerVersion);
    }

    public void verify(Capabilities capabilities) {
        Objects.requireNonNull(capabilities, "capabilities are required");
        if (!browser.equalsIgnoreCase(capabilities.getBrowserName())) {
            throw new IllegalStateException("Frozen browser mismatch: expected " + browser
                    + " but was " + capabilities.getBrowserName());
        }
        requireMatch("Chrome version", chromeVersion, capabilities.getBrowserVersion());
        String resolvedDriverVersion = resolvedDriverVersion(capabilities);
        requireMatch("ChromeDriver version", driverVersion, resolvedDriverVersion);
        // Java is intentionally not a runtime hard-stop. The project compiles to the pinned
        // source level and may execute with the configured local JDK; the manifest field remains
        // provenance only and is reported by the environment record.
    }

    private String resolvedDriverVersion(Capabilities capabilities) {
        Object chromeDetails = capabilities.getCapability("chrome");
        if (!(chromeDetails instanceof Map<?, ?> details)) {
            throw new IllegalStateException("ChromeDriver metadata is unavailable");
        }
        Object version = details.get("chromedriverVersion");
        if (version == null) {
            throw new IllegalStateException("ChromeDriver version is unavailable");
        }
        return version.toString().split(" ", 2)[0];
    }

    private static void requireMatch(String label, String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new IllegalStateException(label + " mismatch: expected " + expected + " but was " + actual);
        }
    }

    private static String require(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(key + " is required in environment.properties");
        }
        return value.trim();
    }

    public record RuntimeSnapshot(String javaRuntimeVersion,
                                  String declaredJavaRuntimeVersion,
                                  String javaTargetRelease,
                                  String chromeVersion,
                                  String chromeDriverVersion,
                                  String seleniumVersion,
                                  String mavenVersion,
                                  String webDriverManagerVersion) { }
}
