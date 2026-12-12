package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The edit-pet form. */
public final class PetClinicPetForm {
    private static final By SUBMIT = By.cssSelector("form button[type='submit']");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicPetForm(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Waits for the form to be shown, then submits it with the values the application pre-filled. */
    public void submitUnchanged() {
        PetClinicClicks.clickAndAwaitRedirect(driver, new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(SUBMIT)), timeoutSeconds);
    }
}
