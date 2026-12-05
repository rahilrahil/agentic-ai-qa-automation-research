package com.raheel.agenticqa.experiments;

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

    public record Result(boolean verified, String explanation) {
        static Result denied(String explanation) { return new Result(false, explanation); }
    }
}
