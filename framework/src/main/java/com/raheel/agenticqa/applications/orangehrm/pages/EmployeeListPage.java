package com.raheel.agenticqa.applications.orangehrm.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Minimal PIM employee-list page used for the non-destructive OrangeHRM basic flow. */
public final class EmployeeListPage extends BasePage {
    /**
     * The employee-list table is the intended target of the baseline flow.
     * Keeping this locator in the page object makes an application-source
     * locator change observable without changing the test's intended action.
     */
    private static final By EMPLOYEE_LIST = By.cssSelector(".orangehrm-employee-list");

    public EmployeeListPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean isReady() {
        return wait.urlContains("/pim/") && wait.visible(EMPLOYEE_LIST).isDisplayed();
    }
}
