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
    private static final By PAGE_CONTAINER = By.cssSelector(".orangehrm-background-container");
    private static final By ADD_EMPLOYEE = By.cssSelector(".orangehrm-header-container button");

    public EmployeeListPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean isReady() {
        return isReady(EMPLOYEE_LIST);
    }

    /**
     * Baseline navigation proves that the employee-list screen is open.  The
     * table component can legitimately remain empty while its asynchronous
     * response is settling, so the baseline flow uses the page container.
     * Locator-drift scenarios continue to use isReady() and EMPLOYEE_LIST.
     */
    public boolean pageIsReady() {
        return wait.urlContains("/pim/") && wait.visible(PAGE_CONTAINER).isDisplayed();
    }

    /** Used only by the registered locator-drift recovery callback. */
    public boolean isReady(By listLocator) {
        if (listLocator == null) throw new IllegalArgumentException("listLocator is required");
        return wait.urlContains("/pim/") && wait.visible(listLocator).isDisplayed();
    }

    public void openAddEmployeeForm() { wait.clickable(ADD_EMPLOYEE).click(); }
}
