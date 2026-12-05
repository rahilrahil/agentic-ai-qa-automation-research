package com.raheel.agenticqa.evidence;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.events.WebDriverListener;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;

/** Captures browser actions without altering the application or exposing input secrets. */
public final class EvidenceWebDriverListener implements WebDriverListener {
    @Override public void beforeGet(WebDriver driver, String url) { record("NAVIGATION_START", "Opening URL", "url", url); }
    @Override public void afterGet(WebDriver driver, String url) { record("NAVIGATION_END", "URL opened", "url", url); }
    @Override public void beforeFindElement(WebDriver driver, By locator) { record("LOCATOR_LOOKUP", "Finding element", "locator", String.valueOf(locator)); }
    @Override public void beforeClick(WebElement element) { record("CLICK_START", "Clicking element", "element", String.valueOf(element)); }
    @Override public void afterClick(WebElement element) { record("CLICK_END", "Element clicked", "element", String.valueOf(element)); }
    @Override public void beforeClear(WebElement element) { record("CLEAR", "Clearing input", "element", String.valueOf(element)); }
    @Override public void beforeSendKeys(WebElement element, CharSequence... keys) {
        String elementText = String.valueOf(element);
        String value = elementText.toLowerCase().matches(".*(password|card|security|answer).*" )
                ? "[REDACTED]" : Arrays.toString(keys);
        record("INPUT", "Sending input", "element", elementText, "value", value);
    }
    @Override public void onError(Object target, Method method, Object[] args, InvocationTargetException error) {
        record("BROWSER_ERROR", error.getCause() == null ? error.toString() : error.getCause().toString(), "method", method.getName());
    }

    private void record(String type, String message, String... values) {
        ScenarioEvidenceRecorder recorder = EvidenceContext.current();
        if (recorder == null) return;
        java.util.Map<String, String> details = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) details.put(values[i], values[i + 1]);
        if (EvidenceContext.currentStep() != null) details.put("cucumberStep", EvidenceContext.currentStep());
        if (EvidenceContext.currentPhase() != null) details.put("phase", EvidenceContext.currentPhase());
        recorder.record(type, message, details);
    }
}
