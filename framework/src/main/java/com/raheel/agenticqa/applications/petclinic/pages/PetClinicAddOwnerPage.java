package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic add-owner form page. */
public final class PetClinicAddOwnerPage {
    private static final By FIRST_NAME = By.id("firstName");
    private static final By LAST_NAME = By.id("lastName");
    private static final By ADDRESS = By.id("address");
    private static final By CITY = By.id("city");
    private static final By TELEPHONE = By.id("telephone");
    private static final By SUBMIT_BUTTON = By.cssSelector("button[type='submit']");
    // After a successful add the page redirects to /owners/{id} showing "Owner Information"
    private static final By OWNER_DETAIL_HEADING = By.cssSelector("h2");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicAddOwnerPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicAddOwnerPage open(String baseUrl) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners/new");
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
     * Fills all owner fields and submits the form.
     * Returns true when the redirect lands on the owner detail page.
     */
    public boolean addOwner(String firstName, String lastName, String address, String city, String telephone) {
        clearAndType(FIRST_NAME, firstName);
        clearAndType(LAST_NAME, lastName);
        clearAndType(ADDRESS, address);
        clearAndType(CITY, city);
        clearAndType(TELEPHONE, telephone);
        driver.findElement(SUBMIT_BUTTON).click();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.urlContains("/owners/"));
            String heading = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(OWNER_DETAIL_HEADING))
                    .getText();
            return "Owner Information".equals(heading);
        } catch (Exception e) {
            return false;
        }
    }

    private void clearAndType(By locator, String value) {
        var element = driver.findElement(locator);
        element.clear();
        element.sendKeys(value);
    }
}
