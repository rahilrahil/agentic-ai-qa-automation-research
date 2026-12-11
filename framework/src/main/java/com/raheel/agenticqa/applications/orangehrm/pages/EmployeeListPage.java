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
    private static final By RULES_ONLY_FALLBACK = By.cssSelector(".orangehrm-employee-grid");
    private static final By PAGE_CONTAINER = By.cssSelector(".orangehrm-background-container");
    private static final By TABLE_BODY = By.cssSelector(".oxd-table-body");
    private static final By TABLE_ROWS = By.cssSelector(".oxd-table-body .oxd-table-row");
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

    /** B1 uses only this preapproved alternate employee-grid region, and only if unique. */
    public boolean hasUniqueVisibleRulesFallback() {
        return driver.findElements(RULES_ONLY_FALLBACK).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).count() == 1;
    }

    /** Confirms an explicit empty employee table only after the employee-list route is open. */
    public boolean hasEmptyEmployeeList() {
        if (!driver.getCurrentUrl().contains("/pim/")) return false;
        try {
            wait.visible(PAGE_CONTAINER);
            wait.visible(TABLE_BODY);
            return driver.findElements(TABLE_ROWS).isEmpty();
        } catch (RuntimeException notAResultTable) {
            return false;
        }
    }

    public void openAddEmployeeForm() { wait.clickable(ADD_EMPLOYEE).click(); }
}
