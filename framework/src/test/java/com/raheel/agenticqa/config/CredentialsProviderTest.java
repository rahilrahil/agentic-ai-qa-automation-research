package com.raheel.agenticqa.config;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CredentialsProviderTest {
    private final FrameworkConfig.ApplicationConfig orangeHrm =
            new ConfigLoader(Map.of(), Map.of()).load().application(ApplicationUnderTest.ORANGE_HRM);

    @Test
    void loadsCredentialsUsingConfiguredVariableNames() {
        Credentials credentials = new CredentialsProvider(Map.of(
                "ORANGEHRM_USERNAME", "research-user",
                "ORANGEHRM_PASSWORD", "research-password")).load(orangeHrm);

        assertThat(credentials.username()).isEqualTo("research-user");
        assertThat(credentials.password()).isEqualTo("research-password");
        assertThat(credentials.toString()).doesNotContain("research-user", "research-password");
    }

    @Test
    void reportsTheMissingVariableNameWithoutPrintingASecret() {
        assertThatThrownBy(() -> new CredentialsProvider(Map.of()).load(orangeHrm))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ORANGEHRM_USERNAME");
    }
}
