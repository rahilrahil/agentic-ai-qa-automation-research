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

    @Test
    void liveB2RejectsRemoteApplicationUrls() throws Exception {
        var manifest = verifiedManifest();
        var config = remoteJuiceConfiguration();

        var result = new SandboxVerification().verify(manifest, config);

        assertThat(result.verified()).isFalse();
        assertThat(result.explanation()).contains("loopback");
    }

    @Test
    void liveB2AcceptsTheSelectedLoopbackApplication() throws Exception {
        var manifest = verifiedManifest();
        var config = new com.raheel.agenticqa.config.ConfigLoader().load();

        assertThat(new SandboxVerification().verify(manifest, config).verified()).isTrue();
    }

    private java.nio.file.Path verifiedManifest() throws Exception {
        var manifest = Files.createTempFile("sandbox-", ".properties");
        Files.writeString(manifest, """
                sandbox.localOnly=true
                sandbox.realWorldActions=false
                sandbox.platformInterlocks=true
                sandbox.emergencyStop=true
                """);
        return manifest;
    }

    private com.raheel.agenticqa.config.FrameworkConfig remoteJuiceConfiguration() {
        var base = new com.raheel.agenticqa.config.ConfigLoader().load();
        var juice = base.applications().juiceShop();
        var remoteJuice = new com.raheel.agenticqa.config.FrameworkConfig.ApplicationConfig(
                juice.displayName(), "https://example.com/", juice.healthPath(), juice.username(), juice.password());
        return new com.raheel.agenticqa.config.FrameworkConfig(base.runtime(),
                new com.raheel.agenticqa.config.FrameworkConfig.ExecutionConfig(
                        java.util.Set.of(com.raheel.agenticqa.core.model.ApplicationUnderTest.JUICE_SHOP)),
                new com.raheel.agenticqa.config.FrameworkConfig.ApplicationsConfig(
                        base.applications().orangeHrm(), remoteJuice, base.applications().springPetClinic()),
                base.scenarioRegister(), base.testData());
    }
}
