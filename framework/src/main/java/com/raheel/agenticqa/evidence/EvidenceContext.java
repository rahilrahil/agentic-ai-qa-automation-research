package com.raheel.agenticqa.evidence;

/** Holds the evidence recorder for the current scenario thread. */
public final class EvidenceContext {
    private static final ThreadLocal<ScenarioEvidenceRecorder> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_STEP = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_PHASE = new ThreadLocal<>();

    private EvidenceContext() {
    }

    public static void open(ScenarioEvidenceRecorder recorder) {
        CURRENT.set(recorder);
    }

    public static ScenarioEvidenceRecorder current() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
        CURRENT_STEP.remove();
        CURRENT_PHASE.remove();
    }

    public static void step(String stepText) {
        CURRENT_STEP.set(stepText);
    }

    public static String currentStep() {
        return CURRENT_STEP.get();
    }

    /** Tags low-level browser events with their research evidence phase. */
    public static void phase(String phase) {
        if (phase == null || phase.isBlank()) CURRENT_PHASE.remove();
        else CURRENT_PHASE.set(phase);
    }

    public static String currentPhase() {
        return CURRENT_PHASE.get();
    }
}
