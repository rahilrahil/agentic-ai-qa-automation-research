package com.raheel.agenticqa.bdd.runner;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Makes every failed foundation scenario produce a failed Maven/JUnit result. */
public final class FoundationCucumberTest {
    @Test
    void allFoundationScenariosPass() {
        byte exitCode = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--plugin", "pretty",
                "--plugin", "summary",
                "--tags", "@foundation",
                "classpath:features/foundation"
        }, Thread.currentThread().getContextClassLoader());

        assertEquals(0, exitCode, "At least one foundation scenario failed");
    }
}

