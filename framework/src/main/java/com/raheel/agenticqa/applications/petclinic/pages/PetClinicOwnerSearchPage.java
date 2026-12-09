package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic owner search and results page — the primary navigable function. */
public final class PetClinicOwnerSearchPage {
    // The .btn-primary class is the locator drift target: the LOCATOR fault removes it
    // while keeping type="submit" so form submission still works for the independent oracle.
    private static final By FIND_OWNER_BUTTON = By.cssSelector("button[type='submit'].btn-primary");
    private static final By LAST_NAME_FIELD = By.id("lastName");
    private static final By OWNER_TABLE = By.cssSelector("table.table");
    private static final By OWNER_ROWS = By.cssSelector("table.table tbody tr");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicOwnerSearchPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicOwnerSearchPage open(String baseUrl) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners/find");
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(FIND_OWNER_BUTTON));
        return this;
    }

    /** Submits an empty search, which returns all owners in the seed data. */
    public PetClinicOwnerSearchPage searchAll() {
        driver.findElement(FIND_OWNER_BUTTON).click();
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(OWNER_TABLE));
        return this;
    }

    /**
     * Types a last name and submits the search.
     * When exactly one owner matches, PetClinic redirects directly to that owner's detail page.
     */
    public PetClinicOwnerSearchPage searchByLastName(String lastName) {
        var field = driver.findElement(LAST_NAME_FIELD);
        field.clear();
        field.sendKeys(lastName);
        driver.findElement(FIND_OWNER_BUTTON).click();
        return this;
    }

    public boolean hasOwnerResults() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.presenceOfElementLocated(OWNER_TABLE));
            return !driver.findElements(OWNER_ROWS).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
