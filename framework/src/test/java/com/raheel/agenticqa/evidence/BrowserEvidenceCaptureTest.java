package com.raheel.agenticqa.evidence;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BrowserEvidenceCaptureTest {
    @Test
    void writesSanitizedDomSnapshot() throws Exception {
        WebDriver driver = (WebDriver) Proxy.newProxyInstance(
                WebDriver.class.getClassLoader(), new Class[]{WebDriver.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPageSource" -> "<input name='password' value='password=secret'>";
                    case "getCurrentUrl" -> "http://localhost:3000/";
                    case "getTitle" -> "Juice Shop";
                    default -> null;
                });
        var output = Files.createTempDirectory("dom-evidence");
        var path = new BrowserEvidenceCapture().captureDom(driver, output);
        assertThat(Files.readString(path)).contains("[REDACTED]").doesNotContain("secret");
    }

    @Test
    void keepsFailureAndFinalDomSnapshotsSeparate() throws Exception {
        AtomicInteger pageNumber = new AtomicInteger();
        WebDriver driver = (WebDriver) Proxy.newProxyInstance(
                WebDriver.class.getClassLoader(), new Class[]{WebDriver.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPageSource" -> pageNumber.incrementAndGet() == 1
                            ? "<main>controlled failure state</main>"
                            : "<main>reset baseline state</main>";
                    default -> null;
                });
        var output = Files.createTempDirectory("dom-phase-evidence");
        var capture = new BrowserEvidenceCapture();

        var failure = capture.captureDom(driver, output, "dom-failure.html");
        var finalState = capture.captureDom(driver, output, "dom-final.html");

        assertThat(failure.getFileName().toString()).isEqualTo("dom-failure.html");
        assertThat(finalState.getFileName().toString()).isEqualTo("dom-final.html");
        assertThat(Files.readString(failure)).contains("controlled failure state");
        assertThat(Files.readString(finalState)).contains("reset baseline state");
    }
}
