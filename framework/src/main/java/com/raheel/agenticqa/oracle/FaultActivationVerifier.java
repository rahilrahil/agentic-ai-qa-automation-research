package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.net.HttpURLConnection;
import java.net.URI;

/** Hidden validator for whether the controlled fault was actually present before diagnosis. */
public final class FaultActivationVerifier {
    public OracleResult verify(String scenarioId, WebDriver driver, FrameworkConfig config) {
        if (scenarioId == null || scenarioId.isBlank() || driver == null || config == null) {
            return new OracleResult(OracleOutcome.UNKNOWN, "Fault activation inputs were unavailable");
        }
        try {
            return switch (scenarioId) {
                case "PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001" -> juiceLocator(driver);
                case "PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001" -> orangeLocator(driver);
                case "PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001" -> orangeRegression(driver);
                case "PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001" ->
                        unavailable(config.applications().juiceShop().healthUrl(), "Juice Shop");
                case "PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001" ->
                        juiceTiming(config.applications().juiceShop().baseUrl());
                case "PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001" -> juiceRegression(driver);
                case "PILOT-ORANGEHRM-TIMING-LOGIN-001" -> orangeTiming(config.applications().orangeHrm().baseUrl());
                case "PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001" -> petClinicLocator(driver);
                case "PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001" ->
                        unavailable(config.applications().springPetClinic().healthUrl(), "PetClinic");
                case "PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001" -> petClinicRegression(driver);
                default -> new OracleResult(OracleOutcome.UNKNOWN, "No fault validator registered for this scenario");
            };
        } catch (RuntimeException failure) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "Fault activation could not be verified: " + failure.getClass().getSimpleName());
        }
    }

    private OracleResult juiceLocator(WebDriver driver) {
        var changed = driver.findElements(By.cssSelector("#searchQuery button.search-toggle")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed)
                .filter(element -> "Open product search".equals(element.getAttribute("aria-label"))).count();
        boolean originalGone = driver.findElements(By.cssSelector("#searchQuery button[aria-label='Open search']")).isEmpty();
        boolean active = changed == 1 && originalGone;
        return new OracleResult(active ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden Juice Shop fault check: locator label changed and original locator is absent=" + active);
    }

    private OracleResult petClinicLocator(WebDriver driver) {
        long changed = driver.findElements(By.cssSelector("button[type='submit'].btn-secondary")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).count();
        boolean originalGone = driver.findElements(By.cssSelector("button[type='submit'].btn-primary")).isEmpty();
        boolean active = changed == 1 && originalGone;
        return new OracleResult(active ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden PetClinic fault check: Find Owner submit class changed and original locator is absent=" + active);
    }

    private OracleResult orangeLocator(WebDriver driver) {
        long changed = driver.findElements(By.cssSelector(".orangehrm-employee-grid")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).count();
        boolean originalGone = driver.findElements(By.cssSelector(".orangehrm-employee-list")).isEmpty();
        boolean active = changed == 1 && originalGone;
        return new OracleResult(active ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden OrangeHRM fault check: employee-list region changed and original locator is absent=" + active);
    }

    private OracleResult orangeRegression(WebDriver driver) {
        boolean employeeListRoute = driver.getCurrentUrl().contains("/pim/");
        boolean tablePresent = !driver.findElements(By.cssSelector(".oxd-table-body")).isEmpty();
        boolean rowsAbsent = driver.findElements(By.cssSelector(".oxd-table-body .oxd-table-row")).isEmpty();
        boolean active = employeeListRoute && tablePresent && rowsAbsent;
        return new OracleResult(active ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden OrangeHRM fault check: employee-list route shows an empty rendered table=" + active);
    }

    private OracleResult juiceRegression(WebDriver driver) {
        boolean empty = driver.findElements(By.cssSelector(".emptyState .noResultText")).stream()
                .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
        return new OracleResult(empty ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden Juice Shop fault check: Apple search has the injected empty-result state=" + empty);
    }

    private OracleResult petClinicRegression(WebDriver driver) {
        if (!driver.getCurrentUrl().contains("/owners")) {
            return new OracleResult(OracleOutcome.FAIL, "Hidden PetClinic fault check: owner-list route was not reached");
        }
        boolean tablePresent = !driver.findElements(By.cssSelector("table.table")).isEmpty();
        boolean rowsAbsent = driver.findElements(By.cssSelector("table.table tbody tr")).isEmpty();
        boolean empty = tablePresent && rowsAbsent;
        return new OracleResult(empty ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Hidden PetClinic fault check: owner-list table is present and empty=" + empty);
    }

    private OracleResult orangeTiming(String url) {
        long expectedDelay = timingDelayMillis();
        long started = System.nanoTime();
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout((int) Math.min(Integer.MAX_VALUE, expectedDelay + 7000));
            int status = connection.getResponseCode();
            try (var stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                if (stream != null) stream.transferTo(java.io.OutputStream.nullOutputStream());
            }
            long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
            boolean delayedResponse = status >= 200 && status < 400 && elapsed >= Math.max(0, expectedDelay - 500);
            return new OracleResult(delayedResponse ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Hidden OrangeHRM timing check: HTTP status=" + status + ", elapsedMillis=" + elapsed
                            + ", configuredMinimumMillis=" + Math.max(0, expectedDelay - 500));
        } catch (Exception unavailable) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "Hidden OrangeHRM timing check could not observe a response: "
                            + unavailable.getClass().getSimpleName());
        }
    }

    private OracleResult juiceTiming(String baseUrl) {
        long expectedDelay = timingDelayMillis();
        long started = System.nanoTime();
        String endpoint = baseUrl.endsWith("/")
                ? baseUrl + "rest/products/search?q=Apple"
                : baseUrl + "/rest/products/search?q=Apple";
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(endpoint).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout((int) Math.min(Integer.MAX_VALUE, expectedDelay + 7000));
            int status = connection.getResponseCode();
            try (var stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                if (stream != null) stream.transferTo(java.io.OutputStream.nullOutputStream());
            }
            long elapsed = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
            boolean delayedResponse = status >= 200 && status < 400
                    && elapsed >= Math.max(0, expectedDelay - 500);
            return new OracleResult(delayedResponse ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Hidden Juice Shop timing check: HTTP status=" + status + ", elapsedMillis=" + elapsed
                            + ", configuredMinimumMillis=" + Math.max(0, expectedDelay - 500));
        } catch (Exception unavailable) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "Hidden Juice Shop timing check could not observe a response: "
                            + unavailable.getClass().getSimpleName());
        }
    }

    private long timingDelayMillis() {
        String configured = System.getenv("AGENTIC_QA_TIMING_DELAY_MS");
        try { return Math.max(0, Long.parseLong(configured == null || configured.isBlank() ? "5000" : configured)); }
        catch (NumberFormatException invalid) { return 5000; }
    }

    private OracleResult unavailable(String url, String application) {
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            int status = connection.getResponseCode();
            boolean down = status < 200 || status >= 400;
            return new OracleResult(down ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Hidden " + application + " fault check: expected service unavailable; HTTP status=" + status);
        } catch (Exception unavailable) {
            return new OracleResult(OracleOutcome.PASS,
                    "Hidden " + application + " fault check: service health request failed as expected");
        }
    }
}
