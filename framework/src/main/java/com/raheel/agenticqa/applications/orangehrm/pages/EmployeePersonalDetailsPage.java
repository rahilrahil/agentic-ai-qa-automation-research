package com.raheel.agenticqa.applications.orangehrm.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Read-only check of the newly persisted employee's personal details. */
public final class EmployeePersonalDetailsPage extends BasePage {
    private static final By FIRST_NAME = By.cssSelector("input.orangehrm-firstname");
    private static final By LAST_NAME = By.cssSelector("input.orangehrm-lastname");

    public EmployeePersonalDetailsPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean containsEmployee(String firstName, String lastName) {
        return wait.urlContains("/pim/viewPersonalDetails/empNumber/")
                && wait.attributeEquals(FIRST_NAME, "value", firstName)
                && wait.attributeEquals(LAST_NAME, "value", lastName);
    }
}
