package com.raheel.agenticqa.config;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfigLoaderTest {

    @Test
    void loadsTheVersionControlledDefaultConfiguration() {
        // The default fixture must stay independent from a caller's external config path.
        FrameworkConfig config = new ConfigLoader(Map.of(), Map.of()).load();

        assertThat(config.runtime().readinessTimeoutSeconds()).isEqualTo(10);
        assertThat(config.application(ApplicationUnderTest.ORANGE_HRM).baseUrl())
                .isEqualTo("http://localhost:8080/orangehrm/");
        assertThat(config.execution().applications())
                .containsExactlyInAnyOrder(ApplicationUnderTest.ORANGE_HRM, ApplicationUnderTest.JUICE_SHOP);
    }

    @Test
    void appliesUrlOverridesWithoutChangingTheVersionControlledFile() {
        ConfigLoader loader = new ConfigLoader(Map.of(
                "ORANGEHRM_BASE_URL", "http://127.0.0.1:18080/orangehrm/"));

        FrameworkConfig config = loader.load();

        assertThat(config.application(ApplicationUnderTest.ORANGE_HRM).baseUrl())
                .isEqualTo("http://127.0.0.1:18080/orangehrm/");
    }

    @Test
    void appliesSupportedJavaSystemPropertyOverrides() {
        ConfigLoader loader = new ConfigLoader(Map.of(), Map.of(
                "runtime.headless", "false",
                "runtime.standardTimeoutSeconds", "7",
                "execution.applications", "JUICE_SHOP"));

        FrameworkConfig config = loader.load();

        assertThat(config.runtime().headless()).isFalse();
        assertThat(config.runtime().standardTimeoutSeconds()).isEqualTo(7);
        assertThat(config.execution().applications()).containsExactly(ApplicationUnderTest.JUICE_SHOP);
    }

    @Test
    void rejectsAnUnsupportedApplicationSelection() {
        ConfigLoader loader = new ConfigLoader(Map.of(), Map.of(
                "execution.applications", "ORANGE_HRM,UNKNOWN_APPLICATION"));

        assertThatThrownBy(loader::load)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported application");
    }

    @Test
    void rejectsAReadinessWaitBeyondTheProposalLimit() {
        String properties = """
                runtime.browser=CHROME
                runtime.headless=true
                runtime.maximize=false
                runtime.windowWidth=1200
                runtime.windowHeight=900
                runtime.standardTimeoutSeconds=5
                runtime.readinessTimeoutSeconds=11
                runtime.screenshotDirectory=artifacts/screenshots
                runtime.resultDirectory=artifacts/results
                execution.applications=ORANGE_HRM,JUICE_SHOP
                applications.orangeHrm.displayName=OrangeHRM
                applications.orangeHrm.baseUrl=http://localhost:8080/
                applications.orangeHrm.healthPath=
                applications.orangeHrm.usernameEnvironmentVariable=ORANGEHRM_USERNAME
                applications.orangeHrm.passwordEnvironmentVariable=ORANGEHRM_PASSWORD
                applications.juiceShop.displayName=Juice Shop
                applications.juiceShop.baseUrl=http://localhost:3000/
                applications.juiceShop.healthPath=
                applications.juiceShop.usernameEnvironmentVariable=JUICESHOP_USERNAME
                applications.juiceShop.passwordEnvironmentVariable=JUICESHOP_PASSWORD
                scenarioRegister=scenarios/example.yaml
                """;

        ConfigLoader loader = new ConfigLoader(Map.of(), Map.of());
        assertThatThrownBy(() -> loader.toFrameworkConfig(loader.read(
                new ByteArrayInputStream(properties.getBytes(StandardCharsets.UTF_8)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not exceed 10");
    }
}

