package com.raheel.agenticqa.applications.orangehrm.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Owns authenticated user-menu behavior, including the reusable logout operation. */
public final class UserMenuComponent extends BaseComponent {
    private static final By MENU_TRIGGER = By.cssSelector(".oxd-userdropdown-tab");
    private static final By LOGOUT_LINK = By.cssSelector("a[href*='/auth/logout']");

    public UserMenuComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public boolean isVisible() {
        return wait.visible(MENU_TRIGGER).isDisplayed();
    }

    public void logout() {
        wait.clickable(MENU_TRIGGER).click();
        wait.clickable(LOGOUT_LINK).click();
    }
}
