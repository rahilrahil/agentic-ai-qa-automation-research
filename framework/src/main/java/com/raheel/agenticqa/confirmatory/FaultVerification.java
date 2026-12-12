package com.raheel.agenticqa.confirmatory;

/**
 * Proof that the intended fault, and only that fault, is active in the application under test.
 *
 * @param faultMarkerPresent  a positive marker of the injected fault was observed (for example the
 *                            altered attribute, delay or response)
 * @param baselineMarkerAbsent a marker that exists only in the clean baseline is absent, so the active
 *                            state is the fault and not a leftover of a previous fault (the pilot's
 *                            timing runs executed on a frontend that still carried a locator fault)
 */
public record FaultVerification(boolean faultMarkerPresent, boolean baselineMarkerAbsent, String detail) {
    public boolean verified() {
        return faultMarkerPresent && baselineMarkerAbsent;
    }
}
