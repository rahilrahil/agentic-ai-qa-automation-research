package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic veterinarians list page — name/specialty table with pagination. */
public final class PetClinicVetsPage {
    private static final By VETS_HEADING = By.cssSelector("h2");
    private static final By VETS_TABLE = By.cssSelector("table.table");
    private static final By VETS_ROWS = By.cssSelector("table.table tbody tr");
    private static final By PAGINATION = By.cssSelector("ul.pagination");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicVetsPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicVetsPage open(String baseUrl) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "vets.html");
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(VETS_TABLE));
        return this;
    }

    /** True when the vet table is visible and contains at least one row. */
    public boolean hasVetResults() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.presenceOfElementLocated(VETS_TABLE));
            return !driver.findElements(VETS_ROWS).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /** True when the pagination control is present (more than one page of vets). */
    public boolean hasPagination() {
        return !driver.findElements(PAGINATION).isEmpty();
    }

    /** Number of vet rows visible on the current page. */
    public int visibleVetCount() {
        return driver.findElements(VETS_ROWS).size();
    }

    public boolean isReady() {
        try {
            String heading = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(VETS_HEADING))
                    .getText();
            return "Veterinarians".equals(heading) && hasVetResults();
        } catch (Exception e) {
            return false;
        }
    }
}
