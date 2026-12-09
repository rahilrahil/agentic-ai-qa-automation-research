package com.raheel.agenticqa.bdd.runner;

import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs UI Cucumber scenarios as one real JUnit integration test.
 *
 * <p>The explicit exit-code assertion is intentional: it prevents Maven from reporting a
 * successful build when Cucumber printed a failed scenario but a suite engine reported zero
 * conventional JUnit tests.</p>
 */
public final class ApplicationsUiSmokeIT {
    @Test
    void allApplicationSmokeScenariosPass() {
        String selectedApplications = new ConfigLoader().load().execution().applications().stream()
                .map(ApplicationsUiSmokeIT::tagFor)
                .collect(Collectors.joining(" or ", "(", ")"));
        // The same properties setting drives server lifecycle and scenario selection.
        String tags = "@ui and @smoke and " + selectedApplications;
        byte exitCode = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--glue", "com.raheel.agenticqa.bdd.hooks",
                "--plugin", "pretty",
                "--plugin", "summary",
                "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                "--plugin", "json:artifacts/results/cucumber-ui-smoke.json",
                "--plugin", "junit:artifacts/results/cucumber-ui-smoke.xml",
                "--tags", tags,
                "classpath:features/ui"
        }, Thread.currentThread().getContextClassLoader());

        assertEquals(0, exitCode, "At least one UI smoke scenario failed");
    }

    private static String tagFor(ApplicationUnderTest application) {
        return switch (application) {
            case ORANGE_HRM -> "@orangehrm";
            case JUICE_SHOP -> "@juiceshop";
            case SPRING_PET_CLINIC -> "@petclinic";
        };
    }
}

