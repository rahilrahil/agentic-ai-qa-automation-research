package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The Add Owner form. */
public final class PetClinicOwnerForm {
    private static final By FIRST_NAME = By.id("firstName");
    private static final By LAST_NAME = By.id("lastName");
    private static final By ADDRESS = By.id("address");
    private static final By CITY = By.id("city");
    private static final By TELEPHONE = By.id("telephone");
    private static final By SUBMIT = By.cssSelector("#add-owner-form button[type='submit']");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicOwnerForm(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Fills every field of the form shown and saves it; returns once the application has accepted the owner. */
    public void register(String firstName, String lastName, String address, String city, String telephone) {
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds)).until(ExpectedConditions.presenceOfElementLocated(FIRST_NAME));
        type(FIRST_NAME, firstName);
        type(LAST_NAME, lastName);
        type(ADDRESS, address);
        type(CITY, city);
        type(TELEPHONE, telephone);
        PetClinicClicks.clickAndAwaitRedirect(driver, driver.findElement(SUBMIT), timeoutSeconds);
    }

    private void type(By locator, String value) {
        WebElement field = driver.findElement(locator);
        field.clear();
        field.sendKeys(value);
    }
}
