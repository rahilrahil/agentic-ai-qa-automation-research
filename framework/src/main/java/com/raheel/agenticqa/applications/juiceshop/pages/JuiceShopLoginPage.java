package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Juice Shop authentication form with no credentials stored in the page object. */
public final class JuiceShopLoginPage extends BasePage {
    private static final By EMAIL = By.id("email");
    private static final By PASSWORD = By.id("password");
    private static final By LOGIN_BUTTON = By.id("loginButton");

    public JuiceShopLoginPage(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public JuiceShopLoginPage open(String baseUrl) {
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(normalizedBase + "#/login");
        wait.visible(EMAIL);
        return this;
    }

    public void loginAs(String username, String password) {
        wait.visible(EMAIL).sendKeys(username);
        driver.findElement(PASSWORD).sendKeys(password);
        wait.clickable(LOGIN_BUTTON).click();
    }
}
