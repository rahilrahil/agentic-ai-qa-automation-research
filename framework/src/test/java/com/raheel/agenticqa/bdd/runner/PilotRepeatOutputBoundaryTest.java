package com.raheel.agenticqa.bdd.runner;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PilotRepeatOutputBoundaryTest {
    @Test
    void createsSeparateAuthoritativeSubdirectories() throws Exception {
        var output = Files.createTempDirectory("pilot-output-").resolve("run");

        PilotRepeatExecutionIT.prepareAuthoritativeOutput(output);

        assertThat(Files.isDirectory(output.resolve("full"))).isTrue();
        assertThat(Files.isDirectory(output.resolve("cucumber-pilot-repeat"))).isTrue();
    }

    @Test
    void refusesToMixAnExistingDataset() throws Exception {
        var output = Files.createTempDirectory("pilot-output-");
        Files.writeString(output.resolve("old-record.json"), "historical");

        assertThatThrownBy(() -> PilotRepeatExecutionIT.prepareAuthoritativeOutput(output))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be new or empty");
    }
}
