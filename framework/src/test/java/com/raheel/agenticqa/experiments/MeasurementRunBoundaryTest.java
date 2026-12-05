package com.raheel.agenticqa.experiments;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MeasurementRunBoundaryTest {
    @Test
    void createsSeparatePhaseDirectories() throws Exception {
        var root = Files.createTempDirectory("measurement-boundary-").resolve("phase");
        var prepared = MeasurementRunBoundary.prepare(root);
        assertThat(prepared).isEqualTo(root.toAbsolutePath().normalize());
        assertThat(Files.isDirectory(root.resolve("full"))).isTrue();
        assertThat(Files.isDirectory(root.resolve("cucumber"))).isTrue();
        assertThat(Files.isDirectory(root.resolve("evidence"))).isTrue();
    }

    @Test
    void refusesToMixAnExistingPhase() throws Exception {
        var root = Files.createTempDirectory("measurement-boundary-").resolve("phase");
        Files.createDirectories(root);
        Files.writeString(root.resolve("existing.json"), "evidence");
        assertThatThrownBy(() -> MeasurementRunBoundary.prepare(root))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("new or empty");
    }
}
