package com.raheel.agenticqa.applications.orangehrm.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** OrangeHRM login page; navigation and post-login UI belong to separate components. */
public final class OrangeHrmLoginPage extends BasePage {
    private static final By USERNAME = By.cssSelector("input[name='username']");
    private static final By PASSWORD = By.cssSelector("input[name='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("button[type='submit']");

    public OrangeHrmLoginPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public OrangeHrmLoginPage open(String url) {
        driver.get(url);
        wait.visible(USERNAME);
        return this;
    }

    public boolean isReady() {
        return wait.visible(USERNAME).isDisplayed()
                && driver.findElement(PASSWORD).isDisplayed()
                && driver.findElement(LOGIN_BUTTON).isDisplayed();
    }

    public void loginAs(String username, String password) {
        wait.visible(USERNAME).sendKeys(username);
        driver.findElement(PASSWORD).sendKeys(password);
        wait.clickable(LOGIN_BUTTON).click();
    }
}

