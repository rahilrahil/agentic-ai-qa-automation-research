package com.raheel.agenticqa.applications.orangehrm.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Minimal PIM employee-list page used for the non-destructive OrangeHRM basic flow. */
public final class EmployeeListPage extends BasePage {
    private static final By FILTER_PANEL = By.cssSelector(".oxd-table-filter");

    public EmployeeListPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean isReady() {
        return wait.urlContains("/pim/") && wait.visible(FILTER_PANEL).isDisplayed();
    }
}
