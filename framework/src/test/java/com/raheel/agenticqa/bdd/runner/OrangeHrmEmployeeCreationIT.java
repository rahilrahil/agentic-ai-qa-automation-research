package com.raheel.agenticqa.bdd.runner;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Executes the full employee form journey and its independent focused scenarios. */
public final class OrangeHrmEmployeeCreationIT {
    @Test
    void employeeCreationJourneysPass() {
        byte exit = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--glue", "com.raheel.agenticqa.bdd.hooks",
                "--plugin", "pretty", "--plugin", "summary",
                "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                "--plugin", "json:artifacts/results/cucumber-orange-employee-creation.json",
                "--tags", "@employee-creation",
                "classpath:features/ui/orangehrm/employee-creation.feature"
        }, Thread.currentThread().getContextClassLoader());
        assertEquals(0, exit, "OrangeHRM employee creation scenario failed");
    }
}
