package com.raheel.agenticqa.oracle;

import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Builds fixed, application-specific postcondition checks outside the agent evidence boundary. */
public final class WebDriverIndependentOracleFactory {
    private WebDriverIndependentOracleFactory() { }

    public static IndependentOracleRegistry forCurrentBrowser(WebDriver driver, FrameworkConfig config) {
        int timeout = config.runtime().standardTimeoutSeconds();
        Map<String, Supplier<OracleResult>> checks = new LinkedHashMap<>();
        checks.put("PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001", () -> juiceSearch(driver, timeout, "Apple"));
        // The timing fault deliberately delays the search response by the configured
        // delay. Use the readiness budget for this oracle; the normal five-second
        // interaction timeout is exactly at the fault boundary and can turn a valid
        // delayed result into an UNKNOWN timeout.
        checks.put("PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001",
                () -> juiceTimingSearch(config.applications().juiceShop().baseUrl(),
                        config.runtime().readinessTimeoutSeconds()));
        checks.put("PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001", () -> juiceSearch(driver, timeout, "Apple"));
        checks.put("PILOT-JUICESHOP-BASELINE-SEARCH-APPLE-001", () -> juiceSearch(driver, timeout, "Apple"));
        checks.put("PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001", () -> juiceSearch(driver, timeout, "Banana"));
        checks.put("PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001",
                () -> serviceHealth(config.applications().juiceShop().healthUrl()));
        checks.put("PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001",
                () -> serviceHealth(config.applications().springPetClinic().healthUrl()));
        checks.put("PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001", () -> orangeEmployeeList(driver, timeout));
        checks.put("PILOT-ORANGEHRM-TIMING-LOGIN-001", () -> orangeLoginReadiness(driver));
        checks.put("PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001", () -> orangeEmployeeList(driver, timeout));
        checks.put("PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001", () -> orangeDashboardRegression(driver, timeout));
        checks.put("PILOT-ORANGEHRM-BASELINE-DASHBOARD-001", () -> orangeDashboard(driver));
        checks.put("PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001",
                () -> serviceHealth(config.applications().orangeHrm().healthUrl()));
        // PetClinic: use owner-link anchors rather than the table.table/tbody locators
        // used in the page objects, so the oracle remains independent of those selectors.
        checks.put("PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001", () -> petClinicOwnerSearchEndpoint(driver));
        checks.put("PILOT-PETCLINIC-TIMING-OWNER-SEARCH-001",
                () -> petClinicOwnerListVisible(driver, config.runtime().readinessTimeoutSeconds()));
        checks.put("PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001",
                () -> petClinicOwnerListVisible(driver, timeout));
        checks.put("PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-002",
                () -> petClinicNamedOwnerVisible(driver, timeout, "Davis"));
        return new IndependentOracleRegistry(checks);
    }

    private static OracleResult juiceSearch(WebDriver driver, int timeout, String query) {
        try {
            String expectedProduct = query.equals("Apple") ? "Apple Juice (1000ml)" : "Banana Juice (1000ml)";
            new WebDriverWait(driver, Duration.ofSeconds(timeout)).until(browser -> {
                boolean searchRoute = browser.getCurrentUrl().contains("/search")
                        && browser.getCurrentUrl().contains("q=" + query);
                boolean grid = !browser.findElements(By.cssSelector(".products-grid")).isEmpty();
                boolean empty = !browser.findElements(By.cssSelector(".emptyState .noResultText")).isEmpty();
                return searchRoute && (grid || empty);
            });
            boolean empty = new JuiceShopHomePage(driver, timeout).productGrid().showsEmptySearchResult();
            boolean visible = !empty && new JuiceShopHomePage(driver, timeout).productGrid()
                    .containsVisibleProductNamed(expectedProduct);
            return new OracleResult(visible ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent product-result check for " + query + ": visible=" + visible + ", empty=" + empty);
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN, "Juice Shop oracle unavailable: " + exception.getClass().getSimpleName());
        }
    }

    /**
     * The timing candidate deliberately delays the application response before
     * the browser can reach the search route. Verify the application postcondition
     * through its permitted HTTP search endpoint, independently of the UI locator
     * flow and without using the hidden fault label or fault validator result.
     */
    private static OracleResult juiceTimingSearch(String baseUrl, int timeoutSeconds) {
        String endpoint = baseUrl.endsWith("/")
                ? baseUrl + "rest/products/search?q=Apple"
                : baseUrl + "/rest/products/search?q=Apple";
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(endpoint).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(Math.max(1000, timeoutSeconds * 1000));
            int status = connection.getResponseCode();
            String body;
            try (var stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                body = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            boolean productPresent = body.contains("Apple Juice (1000ml)") || body.contains("Apple");
            boolean passed = status >= 200 && status < 400 && productPresent;
            return new OracleResult(passed ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent Juice Shop timing search HTTP check: status=" + status
                            + ", appleResultPresent=" + productPresent);
        } catch (Exception unavailable) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "Juice Shop timing search HTTP oracle unavailable: "
                            + unavailable.getClass().getSimpleName());
        }
    }

    private static OracleResult juiceEmptySearch(WebDriver driver, int timeout, String query) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeout)).until(browser ->
                    browser.getCurrentUrl().contains("/search") && browser.getCurrentUrl().contains("q=" + query));
            boolean empty = new JuiceShopHomePage(driver, timeout).productGrid().showsEmptySearchResult();
            return new OracleResult(empty ? OracleOutcome.FAIL : OracleOutcome.PASS,
                    "Independent regression check for " + query + ": empty=" + empty);
        } catch (RuntimeException exception) {
            // The independent postcondition is the product-result state. If the
            // application cannot expose the expected product or empty state after
            // the search route is reached, that is a failed regression outcome,
            // not an agent/evidence UNKNOWN.
            return new OracleResult(OracleOutcome.FAIL,
                    "Independent regression check for " + query + " failed to expose a valid result state: "
                            + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult orangeEmployeeList(WebDriver driver, int timeout) {
        try {
            // The oracle must not reuse the Page Object locator under test: a controlled
            // table-class change must not turn an otherwise populated list into UNKNOWN.
            boolean ready = driver.getCurrentUrl().contains("/pim/");
            int rows;
            try {
                rows = new WebDriverWait(driver, Duration.ofSeconds(timeout)).until(browser -> {
                    int count = browser.findElements(By.cssSelector(".oxd-table-body .oxd-table-row")).size();
                    return count > 0 ? count : null;
                });
            } catch (TimeoutException noRows) {
                rows = 0;
            }
            return new OracleResult(ready && rows > 0 ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent employee-list check: ready=" + ready + ", rows=" + rows);
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN, "OrangeHRM oracle unavailable: " + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult orangeLoginReadiness(WebDriver driver) {
        try {
            boolean loginRoute = driver.getCurrentUrl().contains("/auth/login");
            boolean username = !driver.findElements(By.cssSelector("input[name='username']")).isEmpty();
            boolean password = !driver.findElements(By.cssSelector("input[name='password']")).isEmpty();
            boolean submit = !driver.findElements(By.cssSelector("button[type='submit']")).isEmpty();
            boolean ready = loginRoute && username && password && submit;
            return new OracleResult(ready ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent login-readiness check: route=" + loginRoute
                            + ", username=" + username + ", password=" + password + ", submit=" + submit);
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "OrangeHRM login oracle unavailable: " + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult orangeDashboard(WebDriver driver) {
        boolean visible = !driver.findElements(By.cssSelector(".orangehrm-dashboard-grid")).isEmpty();
        return new OracleResult(visible ? OracleOutcome.PASS : OracleOutcome.FAIL,
                "Independent dashboard root check: " + visible);
    }

    private static OracleResult orangeDashboardRegression(WebDriver driver, int timeout) {
        try {
            boolean root = new WebDriverWait(driver, Duration.ofSeconds(timeout))
                    .until(browser -> !browser.findElements(By.cssSelector(".orangehrm-dashboard-grid")).isEmpty());
            boolean actionSummary = !driver.findElements(By.cssSelector(".orangehrm-todo-list")).stream()
                    .filter(org.openqa.selenium.WebElement::isDisplayed).toList().isEmpty();
            return new OracleResult(root && actionSummary ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent dashboard action-summary check: root=" + root + ", todoList=" + actionSummary);
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.FAIL,
                    "Independent dashboard regression check failed: " + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult petClinicOwnerSearchEndpoint(WebDriver driver) {
        try {
            URI current = URI.create(driver.getCurrentUrl());
            URI endpoint = URI.create(current.getScheme() + "://" + current.getRawAuthority() + "/owners?lastName=");
            HttpURLConnection connection = (HttpURLConnection) endpoint.toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            int status = connection.getResponseCode();
            String html = new String(connection.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            long ownerDetailLinks = Pattern.compile("href=[\\\"'](?:https?://[^/]+)?/owners/\\d+[\\\"']",
                    Pattern.CASE_INSENSITIVE).matcher(html).results().count();
            return new OracleResult(status >= 200 && status < 400 && ownerDetailLinks > 0
                    ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent PetClinic owner-search HTTP check: status=" + status
                            + ", ownerDetailLinks=" + ownerDetailLinks);
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN, "PetClinic owner-search HTTP oracle unavailable: "
                    + exception.getClass().getSimpleName());
        } catch (java.io.IOException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN, "PetClinic owner-search HTTP oracle unavailable: "
                    + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult petClinicOwnerListVisible(WebDriver driver, int timeout) {
        try {
            int links = new WebDriverWait(driver, Duration.ofSeconds(timeout)).until(browser -> {
                int count = petClinicOwnerDetailLinks(browser).size();
                return count > 0 ? count : null;
            });
            return new OracleResult(OracleOutcome.PASS,
                    "Independent PetClinic owner-list check: ownerDetailLinks=" + links);
        } catch (TimeoutException noOwners) {
            return new OracleResult(OracleOutcome.FAIL, "Independent PetClinic owner-list check: no owner results");
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "PetClinic owner-list oracle unavailable: " + exception.getClass().getSimpleName());
        }
    }

    private static OracleResult petClinicNamedOwnerVisible(WebDriver driver, int timeout, String lastName) {
        try {
            boolean found = new WebDriverWait(driver, Duration.ofSeconds(timeout)).until(browser ->
                    petClinicOwnerDetailLinks(browser).stream().anyMatch(link ->
                            link.getText().toLowerCase(java.util.Locale.ROOT)
                                    .contains(lastName.toLowerCase(java.util.Locale.ROOT))));
            return new OracleResult(found ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent PetClinic named-owner check: requested owner link visible=" + found);
        } catch (TimeoutException missingOwner) {
            return new OracleResult(OracleOutcome.FAIL,
                    "Independent PetClinic named-owner check: requested owner link not present");
        } catch (RuntimeException exception) {
            return new OracleResult(OracleOutcome.UNKNOWN,
                    "PetClinic named-owner oracle unavailable: " + exception.getClass().getSimpleName());
        }
    }

    private static List<org.openqa.selenium.WebElement> petClinicOwnerDetailLinks(WebDriver driver) {
        return driver.findElements(By.cssSelector("a[href*='/owners/']")).stream()
                .filter(link -> {
                    String href = link.getAttribute("href");
                    if (href == null) return false;
                    String path = URI.create(href).getPath();
                    return path != null && path.matches(".*/owners/\\d+/?");
                }).toList();
        }

    private static OracleResult serviceHealth(String url) {
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            int code = connection.getResponseCode();
            return new OracleResult(code >= 200 && code < 400 ? OracleOutcome.PASS : OracleOutcome.FAIL,
                    "Independent service-health HTTP status: " + code);
        } catch (Exception exception) {
            return new OracleResult(OracleOutcome.FAIL, "Independent service-health request failed");
        }
    }
}
