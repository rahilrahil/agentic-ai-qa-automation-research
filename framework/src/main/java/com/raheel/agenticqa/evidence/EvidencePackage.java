package com.raheel.agenticqa.evidence;

import com.raheel.agenticqa.scenarios.registry.IntendedAction;

import java.util.List;
import java.util.Optional;

/**
 * Agent-visible evidence contract. Ground truth, injected-fault metadata and oracle outcomes are
 * deliberately absent so later implementations cannot leak them accidentally.
 */
public record EvidencePackage(
        String failedStep,
        String errorMessage,
        String stackTrace,
        IntendedAction intendedAction,
        Optional<String> domOrAccessibility,
        Optional<String> screenshotPath,
        Optional<String> screenshotDataUrl,
        Optional<String> screenshotSha256,
        Optional<String> environmentStatus,
        List<String> permittedRunObservations,
        List<String> recentRunHistory
) {
    public EvidencePackage(String failedStep, String errorMessage, String stackTrace,
                           IntendedAction intendedAction, Optional<String> domOrAccessibility,
                           Optional<String> screenshotPath, Optional<String> environmentStatus,
                           List<String> recentRunHistory) {
        this(failedStep, errorMessage, stackTrace, intendedAction, domOrAccessibility,
                screenshotPath, Optional.empty(), Optional.empty(), environmentStatus, List.of(), recentRunHistory);
    }
}

