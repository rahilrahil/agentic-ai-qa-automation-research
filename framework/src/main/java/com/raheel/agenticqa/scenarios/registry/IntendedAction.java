package com.raheel.agenticqa.scenarios.registry;

/** Records test intent before execution so a future recovery cannot silently change the target. */
public record IntendedAction(String container, String target, String action) {
}

