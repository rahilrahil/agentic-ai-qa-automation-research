package com.raheel.agenticqa.core.browser;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.MutableCapabilities;

import static org.assertj.core.api.Assertions.assertThat;

class EnvironmentManifestTest {
    @Test
    void capturesActualRuntimeAndPinnedBrowserToolchainWithoutAddingAJavaHardStop() {
        EnvironmentManifest manifest = EnvironmentManifest.load();
        MutableCapabilities capabilities = new MutableCapabilities();
        capabilities.setCapability("browserName", "chrome");
        capabilities.setCapability("browserVersion", manifest.chromeVersion());
        capabilities.setCapability("chrome", java.util.Map.of(
                "chromedriverVersion", manifest.driverVersion() + " (C:/test/chromedriver.exe)"));

        EnvironmentManifest.RuntimeSnapshot snapshot = manifest.snapshot(capabilities, "other-installed-runtime");

        assertThat(snapshot.javaRuntimeVersion()).isEqualTo("other-installed-runtime");
        assertThat(snapshot.declaredJavaRuntimeVersion()).isEqualTo("27.0.1.1+4-22");
        assertThat(snapshot.javaTargetRelease()).isEqualTo("21");
        assertThat(snapshot.chromeVersion()).isEqualTo(manifest.chromeVersion());
        assertThat(snapshot.chromeDriverVersion()).isEqualTo(manifest.driverVersion());
        assertThat(snapshot.seleniumVersion()).isEqualTo("4.52.0");
        assertThat(snapshot.mavenVersion()).isEqualTo("3.9.16");
    }
}
