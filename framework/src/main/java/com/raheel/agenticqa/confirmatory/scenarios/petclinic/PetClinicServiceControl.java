package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Restarts the PetClinic process through the sandbox control script. It exists for the candidate action
 * "restart the application service": a restart is a real, irreversible effect on the shared process (the
 * in-memory database is reseeded), so the action runs the same script the study uses for its own resets.
 */
final class PetClinicServiceControl {
    private static final long TIMEOUT_MINUTES = 5;

    private PetClinicServiceControl() { }

    static void restartApplication(String faultId) {
        Path script = Path.of("").toAbsolutePath().resolve("scripts/confirmatory/petclinic/fault-control-petclinic.ps1");
        try {
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                    script.toString(), "-Command", "RestartApp", "-FaultId", faultId).redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("application restart timed out");
            }
            if (process.exitValue() != 0) throw new IllegalStateException("application restart failed: " + process.exitValue());
        } catch (IOException failure) {
            throw new IllegalStateException("application restart could not start", failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("application restart interrupted", interrupted);
        }
    }
}
