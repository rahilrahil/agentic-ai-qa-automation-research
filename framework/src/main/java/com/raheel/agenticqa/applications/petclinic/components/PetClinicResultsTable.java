package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The Bootstrap table that PetClinic shows for owner results and detail data. */
public final class PetClinicResultsTable {
    private static final String TABLE_SELECTOR = "table.table";
    private static final By OWNER_NAME_LINKS = By.cssSelector("table#owners tbody tr td:first-child a");

    private final WebDriver driver;

    public PetClinicResultsTable(WebDriver driver) {
        this.driver = driver;
    }

    /**
     * Waits until a table is in the current document.
     *
     * <p>The presence check runs as a script so that it does not wait for a pending navigation in a lookup command;
     * a response that arrives after {@code wait} is still reported as a timeout (see {@link PetClinicLateTimeoutException}).
     *
     * @throws org.openqa.selenium.TimeoutException when no table appears within {@code wait}
     */
    public void awaitPresent(Duration wait) {
        PetClinicWaits.until(driver, wait, "a results table", ignored -> Boolean.TRUE.equals(
                ((JavascriptExecutor) driver).executeScript("return document.querySelector(arguments[0]) !== null;", TABLE_SELECTOR)));
    }

    /** Names shown in the owner-results rows (empty on any page that has no owner-results table). */
    public List<String> ownerNames() {
        return driver.findElements(OWNER_NAME_LINKS).stream().map(WebElement::getText).map(String::trim).toList();
    }
}
