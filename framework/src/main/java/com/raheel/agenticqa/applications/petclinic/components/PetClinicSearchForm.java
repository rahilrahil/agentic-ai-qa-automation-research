package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The Find Owners form: last-name field, search submit control and the Add Owner link. */
public final class PetClinicSearchForm {
    private static final By LAST_NAME = By.id("lastName");
    /** The selector the original test uses for the submit control. */
    private static final By ORIGINAL_SUBMIT = By.cssSelector("button[type='submit'].btn-primary");
    private static final By SUBMIT_CONTROLS =
            By.cssSelector("#search-owner-form button[type='submit'], #search-owner-form input[type='submit']");
    private static final By PRIMARY_STYLED = By.cssSelector("#search-owner-form .btn-primary");
    private static final By ADD_OWNER_LINK = By.linkText("Add Owner");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicSearchForm(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicSearchForm open(String baseUrl) {
        new PetClinicPage(driver, timeoutSeconds).open(baseUrl, "owners/find");
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(LAST_NAME));
        return this;
    }

    public PetClinicSearchForm enterLastName(String lastName) {
        WebElement field = driver.findElement(LAST_NAME);
        field.clear();
        field.sendKeys(lastName);
        return this;
    }

    /** Clicks the submit control by the selector the original test was written with. */
    public void submitUsingOriginalSelector() {
        PetClinicClicks.click(driver, driver.findElement(ORIGINAL_SUBMIT));
    }

    /** Clicks the submit control (button or input) whose visible label equals {@code label}. */
    public void submitControlLabelled(String label) {
        List<WebElement> controls = driver.findElements(SUBMIT_CONTROLS);
        WebElement match = controls.stream()
                .filter(control -> label.equals(control.getText().trim()) || label.equals(control.getAttribute("value")))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("no submit control labelled '" + label + "'"));
        PetClinicClicks.click(driver, match);
    }

    /** Clicks the first element in the form that carries the primary-button style class. */
    public void clickFirstPrimaryStyledControl() {
        PetClinicClicks.click(driver, driver.findElement(PRIMARY_STYLED));
    }

    public void openAddOwnerForm() {
        PetClinicClicks.click(driver, driver.findElement(ADD_OWNER_LINK));
    }
}
