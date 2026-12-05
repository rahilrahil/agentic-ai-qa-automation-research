package com.raheel.agenticqa.bdd.runner;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Explicit pilot-candidate runner; excluded from the foundation/smoke lifecycle by its IT name. */
public final class JuiceShopCheckoutIT {
    @Test
    void dynamicCheckoutPasses() {
        byte exitCode = Main.run(new String[]{
                "--glue", "com.raheel.agenticqa.bdd.steps",
                "--glue", "com.raheel.agenticqa.bdd.hooks",
                "--plugin", "pretty", "--plugin", "summary",
                "--plugin", "com.raheel.agenticqa.bdd.reporting.EvidenceCucumberPlugin",
                "--plugin", "json:artifacts/results/cucumber-juice-shop-checkout.json",
                "--plugin", "junit:artifacts/results/cucumber-juice-shop-checkout.xml",
                "--tags", "@pilot and @checkout and @juiceshop", "classpath:features/pilot-candidates/juiceshop/checkout.feature"
        }, Thread.currentThread().getContextClassLoader());
        assertEquals(0, exitCode, "Dynamic checkout scenario failed");
    }
}
