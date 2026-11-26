package com.raheel.agenticqa.evidence;

import com.raheel.agenticqa.scenarios.registry.IntendedAction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Builds the agent-visible evidence contract from approved fields only. */
public final class EvidencePackageBuilder {
    private String failedStep;
    private String errorMessage;
    private String stackTrace;
    private IntendedAction intendedAction;
    private Optional<String> domOrAccessibility = Optional.empty();
    private Optional<String> screenshotPath = Optional.empty();
    private Optional<String> environmentStatus = Optional.empty();
    private final List<String> recentRunHistory = new ArrayList<>();

    public EvidencePackageBuilder base(String failedStep, String errorMessage, String stackTrace,
                                       IntendedAction intendedAction) {
        this.failedStep = EvidenceSanitizer.sanitize(failedStep);
        this.errorMessage = EvidenceSanitizer.sanitize(errorMessage);
        this.stackTrace = EvidenceSanitizer.sanitize(stackTrace);
        this.intendedAction = intendedAction;
        return this;
    }

    public EvidencePackageBuilder domOrAccessibility(String value) {
        domOrAccessibility = Optional.ofNullable(EvidenceSanitizer.sanitize(value));
        return this;
    }

    public EvidencePackageBuilder screenshot(String path) {
        screenshotPath = Optional.ofNullable(EvidenceSanitizer.sanitize(path));
        return this;
    }

    public EvidencePackageBuilder environmentStatus(String value) {
        environmentStatus = Optional.ofNullable(EvidenceSanitizer.sanitize(value));
        return this;
    }

    public EvidencePackageBuilder recentRunHistory(List<String> values) {
        recentRunHistory.clear();
        if (values != null) {
            values.stream().map(EvidenceSanitizer::sanitize).forEach(recentRunHistory::add);
        }
        return this;
    }

    public EvidencePackage build() {
        if (failedStep == null || errorMessage == null || stackTrace == null || intendedAction == null) {
            throw new IllegalStateException("Base failure evidence is incomplete");
        }
        return new EvidencePackage(failedStep, errorMessage, stackTrace, intendedAction,
                domOrAccessibility, screenshotPath, environmentStatus, List.copyOf(recentRunHistory));
    }
}
