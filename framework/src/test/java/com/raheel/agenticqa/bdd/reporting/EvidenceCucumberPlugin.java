package com.raheel.agenticqa.bdd.reporting;

import com.raheel.agenticqa.evidence.EvidenceContext;
import com.raheel.agenticqa.evidence.ScenarioEvidenceRecorder;
import io.cucumber.plugin.EventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.TestStepFinished;
import io.cucumber.plugin.event.TestStepStarted;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;

/** Bridges Cucumber's authoritative step result and exception data into the run evidence stream. */
public final class EvidenceCucumberPlugin implements EventListener {
    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestStepFinished.class, this::stepFinished);
        publisher.registerHandlerFor(TestStepStarted.class, this::stepStarted);
    }

    private void stepStarted(TestStepStarted event) {
        if (event.getTestStep() instanceof PickleStepTestStep step) {
            EvidenceContext.step(step.getStepText());
        }
    }

    private void stepFinished(TestStepFinished event) {
        ScenarioEvidenceRecorder recorder = EvidenceContext.current();
        if (recorder == null || !(event.getTestStep() instanceof PickleStepTestStep step)) {
            return;
        }
        var result = event.getResult();
        recorder.record("STEP_RESULT", step.getStepText(), Map.of(
                "status", result.getStatus().name(),
                "durationMs", String.valueOf(result.getDuration().toMillis()),
                "stepLine", String.valueOf(step.getStepLine())));
        if (result.getError() != null) {
            recorder.record("STEP_EXCEPTION", result.getError().toString(), Map.of(
                    "step", step.getStepText(),
                    "stackTrace", stackTrace(result.getError())));
        }
    }

    private static String stackTrace(Throwable error) {
        StringWriter output = new StringWriter();
        error.printStackTrace(new PrintWriter(output));
        return output.toString();
    }
}
