package com.raheel.agenticqa.bdd.runner;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Runs the complete registration journey and its smaller independent scenarios. */
public final class JuiceShopRegistrationIT {
    @Test
    void registrationJourneysPass() {
        byte exit = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--glue", "com.raheel.agenticqa.bdd.hooks",
                "--plugin", "pretty", "--plugin", "summary",
                "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                "--plugin", "json:artifacts/results/cucumber-juice-registration.json",
                "--tags", "@registration", "classpath:features/ui/juiceshop/registration.feature"
        }, Thread.currentThread().getContextClassLoader());
        assertEquals(0, exit, "Registration journey or focused scenario failed");
    }
}
