package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The new-visit form; its date field is pre-filled by the application. */
public final class PetClinicVisitForm {
    private static final By DESCRIPTION = By.id("description");
    private static final By SUBMIT = By.cssSelector("form button[type='submit']");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicVisitForm(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Waits for the form to be shown, which also separates it from the page that linked to it. */
    public PetClinicVisitForm describe(String description) {
        WebElement field = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(DESCRIPTION));
        field.clear();
        field.sendKeys(description);
        return this;
    }

    public void submit() {
        PetClinicClicks.clickAndAwaitRedirect(driver, driver.findElement(SUBMIT), timeoutSeconds);
    }
}
