package com.raheel.agenticqa.confirmatory;

/** Proof that the application is in its unmodified, seeded baseline state, used before and after a fault group. */
public record BaselineVerification(boolean healthy, boolean baselineMarkersPresent, String detail) {
    public boolean verified() {
        return healthy && baselineMarkersPresent;
    }
}
