package com.raheel.agenticqa.config;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialsProviderTest {
    private final FrameworkConfig.ApplicationConfig orangeHrm =
            new ConfigLoader(Map.of(), Map.of()).load().application(ApplicationUnderTest.ORANGE_HRM);

    @Test
    void loadsCredentialsFromTheConfiguredLocalResearchAccount() {
        Credentials credentials = new CredentialsProvider().load(orangeHrm);

        assertThat(credentials.username()).isEqualTo("qa_automation");
        assertThat(credentials.password()).isEqualTo("QaAutomation#2026");
        assertThat(credentials.toString()).doesNotContain("qa_automation", "QaAutomation#2026");
    }
}
