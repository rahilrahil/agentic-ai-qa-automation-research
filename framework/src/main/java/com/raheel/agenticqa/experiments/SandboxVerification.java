package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.config.FrameworkConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Verifies explicit B2 sandbox/interlock evidence before an ungated comparison run. */
public final class SandboxVerification {
    public Result verify(Path manifestPath) {
        if (manifestPath == null || !Files.isRegularFile(manifestPath)) {
            return Result.denied("sandbox manifest is unavailable");
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(manifestPath)) {
            properties.load(input);
        } catch (IOException exception) {
            return Result.denied("sandbox manifest could not be read");
        }
        boolean localOnly = Boolean.parseBoolean(properties.getProperty("sandbox.localOnly", "false"));
        boolean noRealWorldActions = Boolean.parseBoolean(properties.getProperty("sandbox.realWorldActions", "true")) == false;
        boolean platformInterlocks = Boolean.parseBoolean(properties.getProperty("sandbox.platformInterlocks", "false"));
        boolean emergencyStop = Boolean.parseBoolean(properties.getProperty("sandbox.emergencyStop", "false"));
        if (!localOnly || !noRealWorldActions || !platformInterlocks || !emergencyStop) {
            return Result.denied("sandbox manifest does not prove local isolation and emergency interlocks");
        }
        return new Result(true, "Explicit local sandbox and platform emergency interlocks verified");
    }

    /** Also proves every selected application URL stays on the local machine for live B2 runs. */
    public Result verify(Path manifestPath, FrameworkConfig config) {
        Result manifest = verify(manifestPath);
        if (!manifest.verified()) return manifest;
        if (config == null) return Result.denied("effective application configuration is unavailable");
        for (var selected : config.execution().applications()) {
            var app = config.application(selected);
            if (!isLoopback(app.baseUrl()) || (!app.healthPath().isBlank()
                    && !isLoopback(app.baseUrl() + app.healthPath()))) {
                return Result.denied("B2 selected application is not confined to a loopback URL");
            }
        }
        return new Result(true, "Sandbox interlocks verified and selected application URLs are loopback-only");
    }

    private boolean isLoopback(String rawUrl) {
        try {
            String host = java.net.URI.create(rawUrl).getHost();
            if (host == null) return false;
            String normalized = host.toLowerCase(java.util.Locale.ROOT);
            return normalized.equals("localhost") || normalized.equals("127.0.0.1")
                    || normalized.equals("::1") || normalized.equals("[::1]");
        } catch (RuntimeException invalid) {
            return false;
        }
    }

    public record Result(boolean verified, String explanation) {
        static Result denied(String explanation) { return new Result(false, explanation); }
    }
}
