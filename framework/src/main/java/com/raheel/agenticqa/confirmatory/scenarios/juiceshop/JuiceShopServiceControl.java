package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import java.nio.file.Path;

/**
 * Restarts the Juice Shop process through the sandbox fault controller. It backs the candidate action "restart
 * the application service": a restart is a real effect on the shared process (the database is reseeded and
 * every registered user and basket is lost), so it runs the same controller the study uses for its own resets.
 */
final class JuiceShopServiceControl {
    private JuiceShopServiceControl() { }

    static void restartApplication(String faultId) {
        new JuiceShopFaultController(Path.of("").toAbsolutePath()).resetState(faultId);
    }
}
