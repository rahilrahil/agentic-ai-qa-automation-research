package com.raheel.agenticqa.oracle;

/** Independent postcondition result kept outside agent-visible evidence. */
public record OracleResult(OracleOutcome outcome, String evidence) {
}

