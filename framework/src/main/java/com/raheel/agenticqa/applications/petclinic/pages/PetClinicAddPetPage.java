package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic add-pet form page. */
public final class PetClinicAddPetPage {
    private static final By PET_NAME = By.id("name");
    private static final By BIRTH_DATE = By.id("birthDate");
    private static final By PET_TYPE = By.id("type");
    private static final By SUBMIT_BUTTON = By.cssSelector("button[type='submit']");
    // After a successful add the page redirects to /owners/{id}
    private static final By DETAIL_HEADING = By.cssSelector("h2");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicAddPetPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicAddPetPage open(String baseUrl, int ownerId) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners/" + ownerId + "/pets/new");
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(SUBMIT_BUTTON));
        return this;
    }

    public boolean isReady() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(SUBMIT_BUTTON));
            return driver.findElement(SUBMIT_BUTTON).isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Fills the pet form and submits it.
     * petType must be one of: bird, cat, dog, hamster, lizard, snake.
     * Returns true when the redirect lands on the owner detail page.
     */
    public boolean addPet(String name, String birthDate, String petType) {
        var nameField = driver.findElement(PET_NAME);
        nameField.clear();
        nameField.sendKeys(name);

        var dateField = driver.findElement(BIRTH_DATE);
        dateField.clear();
        dateField.sendKeys(birthDate);

        new Select(driver.findElement(PET_TYPE)).selectByVisibleText(petType);

        driver.findElement(SUBMIT_BUTTON).click();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.urlMatches(".*/owners/\\d+$"));
            String heading = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(DETAIL_HEADING))
                    .getText();
            return "Owner Information".equals(heading);
        } catch (Exception e) {
            return false;
        }
    }
}
