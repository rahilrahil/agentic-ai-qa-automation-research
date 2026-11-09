package com.raheel.agenticqa.recovery;

/** Describes one bounded recovery request without authorizing its execution. */
public record RecoveryRequest(String type, String target, String justification) {
}

