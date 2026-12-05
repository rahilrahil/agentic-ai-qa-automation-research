package com.raheel.agenticqa.applications.orangehrm.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.Keys;

/** Small PIM form object for the installed OrangeHRM 5.9 employee creation page. */
public final class AddEmployeePage extends BasePage {
    // OXD renders the field component's class on the input itself.
    private static final By FIRST_NAME = By.cssSelector("input.orangehrm-firstname");
    private static final By LAST_NAME = By.cssSelector("input.orangehrm-lastname");
    private static final By EMPLOYEE_ID = By.cssSelector(".orangehrm-employee-form .oxd-grid-2 input.oxd-input");
    private static final By SAVE = By.cssSelector(".orangehrm-card-container button[type='submit']");

    public AddEmployeePage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }

    public boolean isReady() {
        return wait.urlContains("/pim/addEmployee") && wait.visible(FIRST_NAME).isDisplayed()
                && wait.visible(LAST_NAME).isDisplayed();
    }

    public void enterEmployee(String firstName, String lastName, String employeeId) {
        wait.visible(FIRST_NAME).sendKeys(firstName);
        wait.visible(LAST_NAME).sendKeys(lastName);
        // The server-provided default may already exist in a persistent research database.
        var idField = wait.visible(EMPLOYEE_ID);
        // OXD keeps a Vue model behind this input; select/replace fires keyboard input events.
        idField.sendKeys(Keys.chord(Keys.CONTROL, "a"), employeeId);
        if (!employeeId.equals(idField.getAttribute("value"))) {
            throw new IllegalStateException("Generated employee ID was not accepted by the form");
        }
    }

    public void submit() {
        wait.clickable(SAVE).click();
        wait.urlContains("/pim/viewPersonalDetails/empNumber/");
    }

}
