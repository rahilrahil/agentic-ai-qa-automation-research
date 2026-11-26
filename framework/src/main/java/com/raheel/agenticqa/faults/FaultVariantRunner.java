package com.raheel.agenticqa.faults;

import java.util.Objects;

/** Runs one reversible single-cause variant and always invokes reset in a finally block. */
public final class FaultVariantRunner {
    public FaultRunResult run(FaultVariant variant, FaultAction activate, FaultAction scenario,
                              FaultAction oracle, FaultAction reset) {
        Objects.requireNonNull(variant, "variant is required");
        Objects.requireNonNull(activate, "activate is required");
        Objects.requireNonNull(scenario, "scenario is required");
        Objects.requireNonNull(oracle, "oracle is required");
        Objects.requireNonNull(reset, "reset is required");
        boolean oraclePassed = false;
        try {
            activate.run();
            scenario.run();
            oracle.run();
            oraclePassed = true;
            return new FaultRunResult(variant.id(), true, true);
        } finally {
            reset.run();
        }
    }

    @FunctionalInterface
    public interface FaultAction {
        void run();
    }

    public record FaultRunResult(String variantId, boolean resetRequiredAndInvoked, boolean oracleCompleted) {
    }
}
