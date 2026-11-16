package com.raheel.agenticqa.applications.orangehrm.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Focused representation of OrangeHRM's side navigation rather than a large dashboard page class. */
public final class MainNavigationComponent extends BaseComponent {
    private static final By SIDE_PANEL = By.cssSelector("aside.oxd-sidepanel");
    private static final By PIM_LINK = By.cssSelector("a[href*='/pim/viewPimModule']");

    public MainNavigationComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean isVisible() {
        return wait.visible(SIDE_PANEL).isDisplayed();
    }

    public void openEmployeeList() {
        wait.clickable(PIM_LINK).click();
    }
}

