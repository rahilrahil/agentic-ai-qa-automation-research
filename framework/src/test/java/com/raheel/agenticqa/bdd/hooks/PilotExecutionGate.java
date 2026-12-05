package com.raheel.agenticqa.bdd.hooks;

/** Prevents later pilot scenarios from starting after a failed reset verification. */
public final class PilotExecutionGate {
    private static volatile String failure;

    private PilotExecutionGate() { }

    public static void reset() {
        failure = null;
    }

    public static void fail(String message) {
        failure = message;
    }

    public static void assertOpen() {
        if (failure != null) {
            throw new IllegalStateException("Pilot execution stopped after reset failure: " + failure);
        }
    }
}
