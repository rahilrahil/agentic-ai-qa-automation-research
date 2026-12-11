package com.raheel.agenticqa.config;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.BrowserType;

import java.net.URI;
import java.util.Set;
import java.util.Objects;

/**
 * Immutable effective configuration. Keeping one validated object prevents individual tests from
 * inventing different waits, URLs or browser settings during matched experimental conditions.
 */
public record FrameworkConfig(
        RuntimeConfig runtime,
        ExecutionConfig execution,
        ApplicationsConfig applications,
        String scenarioRegister,
        TestDataConfig testData
) {
    public FrameworkConfig {
        Objects.requireNonNull(runtime, "runtime is required");
        Objects.requireNonNull(execution, "execution is required");
        Objects.requireNonNull(applications, "applications are required");
        requireText(scenarioRegister, "scenarioRegister");
        Objects.requireNonNull(testData, "testData is required");
    }

    /** Backward-compatible constructor for foundation tests that do not exercise checkout. */
    public FrameworkConfig(RuntimeConfig runtime, ExecutionConfig execution,
                           ApplicationsConfig applications, String scenarioRegister) {
        this(runtime, execution, applications, scenarioRegister, TestDataConfig.defaults());
    }

    public record TestDataConfig(String usersWorkbook, JuiceShopCheckoutConfig juiceShop) {
        public TestDataConfig {
            requireText(usersWorkbook, "usersWorkbook");
            Objects.requireNonNull(juiceShop, "juiceShop test data is required");
        }

        public static TestDataConfig defaults() {
            return new TestDataConfig("test-data/test-users.xlsx", JuiceShopCheckoutConfig.defaults());
        }
    }

    public record JuiceShopCheckoutConfig(String cardHolder, String cardNumber,
                                          int expiryMonth, int expiryYear,
                                          String securityQuestion, String securityAnswer) {
        public JuiceShopCheckoutConfig {
            requireText(cardHolder, "cardHolder");
            if (cardNumber == null || !cardNumber.matches("\\d{16}")) {
                throw new IllegalArgumentException("cardNumber must contain exactly 16 digits");
            }
            if (expiryMonth < 1 || expiryMonth > 12) throw new IllegalArgumentException("expiryMonth must be 1-12");
            if (expiryYear < 2000) throw new IllegalArgumentException("expiryYear must be a four-digit year");
            requireText(securityQuestion, "securityQuestion");
            requireText(securityAnswer, "securityAnswer");
        }

        public static JuiceShopCheckoutConfig defaults() {
            return new JuiceShopCheckoutConfig("Test Automation", "1111111111111111", 1, 2099,
                    "Your favorite movie?", "Automation Test Movie");
        }
    }

    /** Defines the applications participating in the current locally controlled run. */
    public record ExecutionConfig(Set<ApplicationUnderTest> applications) {
        public ExecutionConfig {
            applications = Set.copyOf(Objects.requireNonNull(applications, "applications are required"));
            if (applications.isEmpty()) {
                throw new IllegalArgumentException("execution.applications must select at least one application");
            }
        }
    }

    public ApplicationConfig application(ApplicationUnderTest application) {
        return switch (Objects.requireNonNull(application, "application is required")) {
            case ORANGE_HRM -> applications.orangeHrm();
            case JUICE_SHOP -> applications.juiceShop();
            case SPRING_PET_CLINIC -> applications.springPetClinic();
        };
    }

    public record RuntimeConfig(
            BrowserType browser,
            boolean headless,
            boolean maximize,
            int windowWidth,
            int windowHeight,
            int standardTimeoutSeconds,
            int readinessTimeoutSeconds,
            String screenshotDirectory,
            String resultDirectory
    ) {
        public RuntimeConfig {
            Objects.requireNonNull(browser, "browser is required");
            requirePositive(windowWidth, "windowWidth");
            requirePositive(windowHeight, "windowHeight");
            requirePositive(standardTimeoutSeconds, "standardTimeoutSeconds");
            requirePositive(readinessTimeoutSeconds, "readinessTimeoutSeconds");
            if (readinessTimeoutSeconds > 120) {
                // Upper bound raised to 120s for pilot matrix runs where OrangeHRM restart
                // after fault injection requires up to 60s to reach DOM readiness.
                throw new IllegalArgumentException("readinessTimeoutSeconds must not exceed 120");
            }
            requireText(screenshotDirectory, "screenshotDirectory");
            requireText(resultDirectory, "resultDirectory");
        }
    }

    public record ApplicationsConfig(ApplicationConfig orangeHrm, ApplicationConfig juiceShop,
                                      ApplicationConfig springPetClinic) {
        public ApplicationsConfig {
            Objects.requireNonNull(orangeHrm, "orangeHrm configuration is required");
            Objects.requireNonNull(juiceShop, "juiceShop configuration is required");
            Objects.requireNonNull(springPetClinic, "springPetClinic configuration is required");
        }
    }

    public record ApplicationConfig(
            String displayName,
            String baseUrl,
            String healthPath,
            String username,
            String password
    ) {
        public ApplicationConfig {
            requireText(displayName, "displayName");
            requireText(baseUrl, "baseUrl");
            URI uri = URI.create(baseUrl);
            if (uri.getScheme() == null || uri.getHost() == null) {
                throw new IllegalArgumentException("baseUrl must be an absolute HTTP(S) URL");
            }
            healthPath = healthPath == null ? "" : healthPath;
            // Some applications (for example local PetClinic) require no login.
            // Keep empty credentials valid in configuration; Credentials rejects
            // them if an authenticated workflow actually attempts to use them.
            boolean usernameMissing = username == null || username.isBlank();
            boolean passwordMissing = password == null || password.isBlank();
            if (usernameMissing != passwordMissing) {
                throw new IllegalArgumentException("username and password must both be provided or both be empty");
            }
            username = username == null ? "" : username;
            password = password == null ? "" : password;
        }

        public ApplicationConfig withBaseUrl(String override) {
            return new ApplicationConfig(
                    displayName,
                    override,
                    healthPath,
                    username,
                    password);
        }

        public ApplicationConfig withCredentials(String overrideUsername, String overridePassword) {
            return new ApplicationConfig(
                    displayName,
                    baseUrl,
                    healthPath,
                    overrideUsername,
                    overridePassword);
        }

        public String healthUrl() {
            String normalizedBase = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
            String normalizedPath = healthPath.startsWith("/") ? healthPath.substring(1) : healthPath;
            return normalizedBase + normalizedPath;
        }
    }

    private static void requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}

