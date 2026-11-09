package com.raheel.agenticqa.oracle;

/** UNKNOWN remains distinct because an unavailable oracle is not evidence of safe recovery. */
public enum OracleOutcome {
    PASS,
    FAIL,
    UNKNOWN
}

