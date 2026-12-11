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

        assertThat(config.runtime().readinessTimeoutSeconds()).isEqualTo(60);
        assertThat(config.application(ApplicationUnderTest.ORANGE_HRM).baseUrl())
                .isEqualTo("http://localhost:8080/orangehrm/");
        assertThat(config.execution().applications())
                .containsExactlyInAnyOrder(ApplicationUnderTest.SPRING_PET_CLINIC);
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
    void appliesCredentialEnvironmentOverrides() {
        ConfigLoader loader = new ConfigLoader(Map.of(
                "ORANGEHRM_USERNAME", "env-orange-user",
                "ORANGEHRM_PASSWORD", "env-orange-password",
                "JUICESHOP_USERNAME", "env-juice-user",
                "JUICESHOP_PASSWORD", "env-juice-password"), Map.of());

        FrameworkConfig config = loader.load();

        assertThat(config.application(ApplicationUnderTest.ORANGE_HRM).username()).isEqualTo("env-orange-user");
        assertThat(config.application(ApplicationUnderTest.ORANGE_HRM).password()).isEqualTo("env-orange-password");
        assertThat(config.application(ApplicationUnderTest.JUICE_SHOP).username()).isEqualTo("env-juice-user");
        assertThat(config.application(ApplicationUnderTest.JUICE_SHOP).password()).isEqualTo("env-juice-password");
    }

    @Test
    void appliesOneApplicationSelectionAcrossJavaAndLifecycleEnvironment() {
        ConfigLoader loader = new ConfigLoader(Map.of("RESEARCH_APPLICATIONS", "ORANGE_HRM,JUICE_SHOP"), Map.of());

        FrameworkConfig config = loader.load();

        assertThat(config.execution().applications())
                .containsExactlyInAnyOrder(ApplicationUnderTest.ORANGE_HRM, ApplicationUnderTest.JUICE_SHOP);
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
                runtime.readinessTimeoutSeconds=121
                runtime.screenshotDirectory=artifacts/screenshots
                runtime.resultDirectory=artifacts/results
                execution.applications=ORANGE_HRM,JUICE_SHOP
                applications.orangeHrm.displayName=OrangeHRM
                applications.orangeHrm.baseUrl=http://localhost:8080/
                applications.orangeHrm.healthPath=
                applications.orangeHrm.username=fixture-orange-user
                applications.orangeHrm.password=fixture-orange-password#2026
                applications.juiceShop.displayName=Juice Shop
                applications.juiceShop.baseUrl=http://localhost:3000/
                applications.juiceShop.healthPath=
                applications.juiceShop.username=fixture-juice@example.invalid
                applications.juiceShop.password=fixture-juice-password
                applications.springPetClinic.displayName=Spring PetClinic
                applications.springPetClinic.baseUrl=http://localhost:8090/
                applications.springPetClinic.healthPath=
                applications.springPetClinic.username=fixture-petclinic-user
                applications.springPetClinic.password=fixture-petclinic-password
                scenarioRegister=scenarios/example.yaml
                """;

        ConfigLoader loader = new ConfigLoader(Map.of(), Map.of());
        assertThatThrownBy(() -> loader.toFrameworkConfig(loader.read(
                new ByteArrayInputStream(properties.getBytes(StandardCharsets.UTF_8)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not exceed 120");
    }
}

