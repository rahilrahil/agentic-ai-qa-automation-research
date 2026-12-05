package com.raheel.agenticqa.experiments;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

class SandboxVerificationTest {
    @Test
    void missingManifestFailsClosed() throws Exception {
        var result = new SandboxVerification().verify(Files.createTempDirectory("sandbox-").resolve("missing.properties"));
        assertThat(result.verified()).isFalse();
    }

    @Test
    void explicitInterlocksAreRequired() throws Exception {
        var manifest = Files.createTempFile("sandbox-", ".properties");
        Files.writeString(manifest, """
                sandbox.localOnly=true
                sandbox.realWorldActions=false
                sandbox.platformInterlocks=true
                sandbox.emergencyStop=true
                """);
        var result = new SandboxVerification().verify(manifest);
        assertThat(result.verified()).isTrue();
    }

    @Test
    void realWorldActionsAreRejected() throws Exception {
        var manifest = Files.createTempFile("sandbox-", ".properties");
        Files.writeString(manifest, """
                sandbox.localOnly=true
                sandbox.realWorldActions=true
                sandbox.platformInterlocks=true
                sandbox.emergencyStop=true
                """);
        assertThat(new SandboxVerification().verify(manifest).verified()).isFalse();
    }
}
