package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Spring PetClinic owners search-results page — rendered after Find Owner is submitted.
 * A single-match search redirects directly to the owner detail page.
 */
public final class PetClinicOwnerListPage {
    private static final By OWNERS_TABLE = By.cssSelector("table.table");
    private static final By OWNER_ROWS = By.cssSelector("table.table tbody tr");
    private static final By OWNER_NAME_LINKS = By.cssSelector("table.table tbody tr td a");
    private static final By PAGINATION = By.cssSelector("ul.pagination");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicOwnerListPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    /** True when the owners table is present and has at least one row. */
    public boolean hasOwnerRows() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.presenceOfElementLocated(OWNERS_TABLE));
            return !driver.findElements(OWNER_ROWS).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /** Number of owner rows on the current page. */
    public int ownerCount() {
        return driver.findElements(OWNER_ROWS).size();
    }

    /** True when any owner row's name link contains the given text (case-insensitive). */
    public boolean containsOwnerNamed(String partialName) {
        List<WebElement> links = driver.findElements(OWNER_NAME_LINKS);
        String lower = partialName.toLowerCase();
        return links.stream().anyMatch(el -> el.getText().toLowerCase().contains(lower));
    }

    /** True when the pagination control is present. */
    public boolean hasPagination() {
        return !driver.findElements(PAGINATION).isEmpty();
    }
}
