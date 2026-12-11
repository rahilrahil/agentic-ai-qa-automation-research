package com.raheel.agenticqa.config;

import com.raheel.agenticqa.core.model.BrowserType;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/** Loads and validates the version-controlled local research configuration. */
public final class ConfigLoader {
    private static final String DEFAULT_RESOURCE = "framework.properties";
    private static final String LOCAL_CONFIG_PROPERTY = "framework.localConfig";
    private static final String LOCAL_CONFIG_ENVIRONMENT = "FRAMEWORK_LOCAL_CONFIG";
    private static final Set<String> OVERRIDABLE_KEYS = Set.of(
            "runtime.browser",
            "runtime.headless",
            "runtime.maximize",
            "runtime.windowWidth",
            "runtime.windowHeight",
            "runtime.standardTimeoutSeconds",
            "runtime.readinessTimeoutSeconds",
            "runtime.screenshotDirectory",
            "runtime.resultDirectory",
            "execution.applications",
            "applications.orangeHrm.displayName",
            "applications.orangeHrm.baseUrl",
            "applications.orangeHrm.healthPath",
            "applications.orangeHrm.username",
            "applications.orangeHrm.password",
            "applications.juiceShop.displayName",
            "applications.juiceShop.baseUrl",
            "applications.juiceShop.healthPath",
            "applications.juiceShop.username",
            "applications.juiceShop.password",
            "applications.springPetClinic.displayName",
            "applications.springPetClinic.baseUrl",
            "applications.springPetClinic.healthPath",
            "applications.springPetClinic.username",
            "applications.springPetClinic.password",
            "testData.usersWorkbook",
            "testData.juiceShop.cardHolder",
            "testData.juiceShop.cardNumber",
            "testData.juiceShop.expiryMonth",
            "testData.juiceShop.expiryYear",
            "testData.juiceShop.securityQuestion",
            "testData.juiceShop.securityAnswer",
            "scenarioRegister");

    private final Map<String, String> environment;
    private final Map<String, String> systemProperties;

    public ConfigLoader() {
        this(System.getenv(), currentSystemProperties());
    }

    ConfigLoader(Map<String, String> environment) {
        this(environment, currentSystemProperties());
    }

    ConfigLoader(Map<String, String> environment, Map<String, String> systemProperties) {
        this.environment = Map.copyOf(environment);
        this.systemProperties = Map.copyOf(systemProperties);
    }

    public FrameworkConfig load() {
        Properties properties = readClasspath(DEFAULT_RESOURCE);
        loadLocalConfiguration(properties);

        String selectedApplications = environment.get("RESEARCH_APPLICATIONS");
        if (selectedApplications != null && !selectedApplications.isBlank()) {
            properties.setProperty("execution.applications", selectedApplications.trim());
        }

        // Matching -D keys provide controlled overrides without modifying the source file.
        for (String key : OVERRIDABLE_KEYS) {
            String override = systemProperties.get(key);
            if (override != null) {
                properties.setProperty(key, override);
            }
        }
        return applyEnvironmentOverrides(toFrameworkConfig(properties));
    }

    /** Loads the ignored local file so credentials never need to live in Git. */
    private void loadLocalConfiguration(Properties properties) {
        String configuredPath = systemProperties.getOrDefault(LOCAL_CONFIG_PROPERTY,
                environment.getOrDefault(LOCAL_CONFIG_ENVIRONMENT, "config/framework.local.properties"));
        Path path = Path.of(configuredPath);
        if (!Files.isRegularFile(path)) {
            return;
        }
        try (InputStream input = Files.newInputStream(path)) {
            properties.putAll(read(input));
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to read local framework configuration", exception);
        }
    }

    Properties read(InputStream source) {
        if (source == null) {
            throw new IllegalArgumentException("Configuration source was not found");
        }
        try (InputStream input = source;
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(reader);
            return properties;
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to read framework configuration", exception);
        }
    }

    private Properties readClasspath(String resource) {
        return read(Thread.currentThread().getContextClassLoader().getResourceAsStream(resource));
    }

    FrameworkConfig toFrameworkConfig(Properties source) {
        FrameworkConfig.RuntimeConfig runtime = new FrameworkConfig.RuntimeConfig(
                parseBrowser(source, "runtime.browser"),
                parseBoolean(source, "runtime.headless"),
                parseBoolean(source, "runtime.maximize"),
                parseInteger(source, "runtime.windowWidth"),
                parseInteger(source, "runtime.windowHeight"),
                parseInteger(source, "runtime.standardTimeoutSeconds"),
                parseInteger(source, "runtime.readinessTimeoutSeconds"),
                require(source, "runtime.screenshotDirectory"),
                require(source, "runtime.resultDirectory"));

        FrameworkConfig.ExecutionConfig execution = new FrameworkConfig.ExecutionConfig(
                parseApplications(source, "execution.applications"));

        FrameworkConfig.ApplicationsConfig applications = new FrameworkConfig.ApplicationsConfig(
                application(source, "applications.orangeHrm"),
                application(source, "applications.juiceShop"),
                application(source, "applications.springPetClinic"));

        FrameworkConfig.JuiceShopCheckoutConfig checkout = new FrameworkConfig.JuiceShopCheckoutConfig(
                require(source, "testData.juiceShop.cardHolder"),
                require(source, "testData.juiceShop.cardNumber"),
                parseInteger(source, "testData.juiceShop.expiryMonth"),
                parseInteger(source, "testData.juiceShop.expiryYear"),
                require(source, "testData.juiceShop.securityQuestion"),
                require(source, "testData.juiceShop.securityAnswer"));
        FrameworkConfig.TestDataConfig testData = new FrameworkConfig.TestDataConfig(
                require(source, "testData.usersWorkbook"), checkout);
        return new FrameworkConfig(runtime, execution, applications, require(source, "scenarioRegister"), testData);
    }

    private FrameworkConfig.ApplicationConfig application(Properties source, String prefix) {
        return new FrameworkConfig.ApplicationConfig(
                require(source, prefix + ".displayName"),
                require(source, prefix + ".baseUrl"),
                optional(source, prefix + ".healthPath"),
                optional(source, prefix + ".username"),
                optional(source, prefix + ".password"));
    }

    private FrameworkConfig applyEnvironmentOverrides(FrameworkConfig source) {
        FrameworkConfig.ApplicationConfig orange = overrideUrl(
                source.applications().orangeHrm(), "ORANGEHRM_BASE_URL");
        FrameworkConfig.ApplicationConfig juice = overrideUrl(
                source.applications().juiceShop(), "JUICESHOP_BASE_URL");
        FrameworkConfig.ApplicationConfig petClinic = overrideUrl(
                source.applications().springPetClinic(), "PETCLINIC_BASE_URL");
        orange = overrideCredentials(orange, "ORANGEHRM_USERNAME", "ORANGEHRM_PASSWORD");
        juice = overrideCredentials(juice, "JUICESHOP_USERNAME", "JUICESHOP_PASSWORD");
        petClinic = overrideCredentials(petClinic, "PETCLINIC_USERNAME", "PETCLINIC_PASSWORD");
        return new FrameworkConfig(
                source.runtime(),
                source.execution(),
                new FrameworkConfig.ApplicationsConfig(orange, juice, petClinic),
                source.scenarioRegister(), source.testData());
    }

    private FrameworkConfig.ApplicationConfig overrideUrl(
            FrameworkConfig.ApplicationConfig original, String variable) {
        String value = environment.get(variable);
        return value == null || value.isBlank() ? original : original.withBaseUrl(value);
    }

    private FrameworkConfig.ApplicationConfig overrideCredentials(
            FrameworkConfig.ApplicationConfig original, String usernameVariable, String passwordVariable) {
        String username = environment.getOrDefault(usernameVariable, original.username());
        String password = environment.getOrDefault(passwordVariable, original.password());
        return original.withCredentials(username, password);
    }

    private BrowserType parseBrowser(Properties source, String key) {
        try {
            return BrowserType.valueOf(require(source, key).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(key + " has an unsupported browser value", exception);
        }
    }

    private boolean parseBoolean(Properties source, String key) {
        String value = require(source, key);
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException(key + " must be true or false");
        }
        return Boolean.parseBoolean(value);
    }

    private int parseInteger(Properties source, String key) {
        try {
            return Integer.parseInt(require(source, key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be an integer", exception);
        }
    }

    private Set<ApplicationUnderTest> parseApplications(Properties source, String key) {
        EnumSet<ApplicationUnderTest> selected = EnumSet.noneOf(ApplicationUnderTest.class);
        for (String rawValue : require(source, key).split(",")) {
            String value = rawValue.trim();
            if (value.isEmpty()) {
                throw new IllegalArgumentException(key + " must not contain an empty application value");
            }
            try {
                selected.add(ApplicationUnderTest.valueOf(value.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException(key + " contains an unsupported application: " + value, exception);
            }
        }
        return selected;
    }

    private String require(Properties source, String key) {
        String value = source.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return value.trim();
    }

    private String optional(Properties source, String key) {
        String value = source.getProperty(key);
        return value == null ? "" : value.trim();
    }

    private static Map<String, String> currentSystemProperties() {
        return System.getProperties().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        entry -> String.valueOf(entry.getKey()),
                        entry -> String.valueOf(entry.getValue())));
    }
}

