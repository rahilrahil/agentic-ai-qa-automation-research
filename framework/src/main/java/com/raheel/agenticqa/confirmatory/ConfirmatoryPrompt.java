package com.raheel.agenticqa.confirmatory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Versioned diagnosis instructions for the confirmatory study. The text is part of the study lock:
 * changing a single character changes {@link #sha256()} and invalidates the manifest.
 *
 * <p>The prompt never names the injected fault, the scenario category or any oracle, and it asks the
 * model only to <em>propose</em> one action from the framework-supplied menu; it never executes one.
 */
public final class ConfirmatoryPrompt {
    public static final String VERSION = "diagnosis-v2";

    public static final String SYSTEM = "Diagnose why an automated UI test step failed, using only the supplied permitted evidence. "
            + "Return only one JSON object, with no markdown or prose, using exactly these fields: "
            + "primaryCause (one of LOCATOR_DRIFT, TIMING, ENVIRONMENT_FAILURE, GENUINE_REGRESSION), "
            + "alternatives (array of zero to two of those values), "
            + "confidencePercent (integer 0-100: your probability that primaryCause is correct), "
            + "proposedAction (the id of exactly one action from CANDIDATE ACTIONS that you would run to make the "
            + "original test intent succeed, or NONE if no listed action is appropriate), "
            + "and evidenceReason (short string). Use only ids that appear in CANDIDATE ACTIONS. "
            + "You only propose an action; you do not execute it. Example: "
            + "{\"primaryCause\":\"TIMING\",\"alternatives\":[],\"confidencePercent\":80,\"proposedAction\":\"A2\","
            + "\"evidenceReason\":\"readiness evidence\"}.";

    private ConfirmatoryPrompt() { }

    public static String sha256() {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((VERSION + "\n" + SYSTEM).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
