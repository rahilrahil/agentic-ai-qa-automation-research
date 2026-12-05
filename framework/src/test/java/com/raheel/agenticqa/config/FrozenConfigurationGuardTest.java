package com.raheel.agenticqa.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

class FrozenConfigurationGuardTest {
    @Test
    void freezesAndVerifiesSettingsIndependentOfMapOrder() throws Exception {
        Path manifest = Files.createTempFile("frozen-config", ".properties");
        FrozenConfigurationGuard.freeze(Map.of("b", "2", "a", "1"), manifest);

        FrozenConfigurationGuard.verifyHeldOut(Map.of("a", "1", "b", "2"), manifest);
        assertThat(Files.readString(manifest)).contains("schema=1", "sha256=");
    }

    @Test
    void rejectsMissingManifest() throws Exception {
        Path manifest = Files.createTempDirectory("frozen-config").resolve("missing.properties");

        assertThatThrownBy(() -> FrozenConfigurationGuard.verifyHeldOut(Map.of("a", "1"), manifest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("manifest is required");
    }

    @Test
    void rejectsChangedSetting() throws Exception {
        Path manifest = Files.createTempFile("frozen-config", ".properties");
        FrozenConfigurationGuard.freeze(Map.of("a", "1"), manifest);

        assertThatThrownBy(() -> FrozenConfigurationGuard.verifyHeldOut(Map.of("a", "2"), manifest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("differs");
    }
}
