package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/** Fixed scenario-to-check registry kept outside agent decision inputs. */
public final class IndependentOracleRegistry implements OutcomeOracle {
    private final Map<String, Supplier<OracleResult>> checks;

    public IndependentOracleRegistry(Map<String, Supplier<OracleResult>> checks) {
        Objects.requireNonNull(checks, "checks is required");
        if (checks.keySet().stream().anyMatch(id -> id == null || id.isBlank())) {
            throw new IllegalArgumentException("Oracle IDs must not be blank");
        }
        this.checks = Map.copyOf(checks);
    }

    @Override
    public OracleResult verify(ScenarioDefinition scenario) {
        Objects.requireNonNull(scenario, "scenario is required");
        Supplier<OracleResult> check = checks.get(scenario.id());
        if (check == null) return new OracleResult(OracleOutcome.UNKNOWN, "No independent oracle is registered");
        OracleResult result = check.get();
        return result == null ? new OracleResult(OracleOutcome.UNKNOWN, "Oracle returned no result") : result;
    }
}
