package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;

/**
 * Controls which fault, if any, is active in an application. Implementations must make activation
 * idempotent and must restore the seeded data on {@link #resetState}; callers verify the result through
 * the scenario's own {@link ConfirmatoryScenario#verifyFault} rather than trusting the controller.
 */
public interface FaultController {
    /** @param browserBaseUrl where the browser must go (may be a fault proxy); @param directBaseUrl the application itself */
    record Endpoint(String browserBaseUrl, String directBaseUrl) { }

    /** Makes the fault active and returns the endpoints to use. */
    Endpoint activate(String faultId);

    /** Restarts the application with the same fault active and the seeded data restored. */
    Endpoint resetState(String faultId);

    /** Removes every fault and restores the verified baseline build. */
    Endpoint baseline(ApplicationUnderTest application);
}
