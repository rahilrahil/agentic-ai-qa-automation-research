package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import java.util.function.Predicate;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Waits that enforce their limit even when a single driver command blocks past it. */
final class PetClinicWaits {
    private PetClinicWaits() { }

    /**
     * @throws PetClinicLateTimeoutException when the condition held but only after {@code limit} had passed
     * @throws org.openqa.selenium.TimeoutException when the condition never held within the limit
     */
    static void until(WebDriver driver, Duration limit, String description, Predicate<WebDriver> condition) {
        long start = System.nanoTime();
        new WebDriverWait(driver, limit).withMessage("waiting for " + description).until(condition::test);
        if (System.nanoTime() - start > limit.toNanos() + Duration.ofMillis(500).toNanos()) {
            throw new PetClinicLateTimeoutException("Expected condition failed: waiting for " + description
                    + " (tried for " + limit.toSeconds() + " second(s))");
        }
    }
}
