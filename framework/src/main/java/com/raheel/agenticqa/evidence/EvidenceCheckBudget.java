package com.raheel.agenticqa.evidence;

import java.util.EnumSet;
import java.util.Optional;
import java.util.function.Supplier;

/** Counts every requested check, including unavailable results, and rejects a third request. */
public final class EvidenceCheckBudget {
    public static final int MAX_CHECKS = 2;

    private final EnumSet<DiagnosticCheck> requested = EnumSet.noneOf(DiagnosticCheck.class);

    public Optional<String> request(DiagnosticCheck check, Supplier<Optional<String>> provider) {
        if (requested.size() >= MAX_CHECKS) {
            throw new CheckLimitExceededException("Maximum two additional diagnostic checks allowed");
        }
        if (!requested.add(check)) {
            throw new IllegalArgumentException("A diagnostic check may be requested only once: " + check);
        }
        Optional<String> result = provider == null ? Optional.empty() : provider.get();
        return result == null ? Optional.empty() : result.map(EvidenceSanitizer::sanitize);
    }

    public int usedChecks() {
        return requested.size();
    }

    public static final class CheckLimitExceededException extends RuntimeException {
        public CheckLimitExceededException(String message) {
            super(message);
        }
    }
}
