package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import java.util.Objects;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;

/**
 * The credentials form of the login page with the submit control addressed by a caller-chosen id.
 * {@code JuiceShopLoginPage} fixes the id of the original control; this component serves flows that must
 * submit through a different one. Credentials are always parameters and never stored.
 */
public final class JuiceShopLoginForm extends BaseComponent {
    private static final By EMAIL = By.id("email");
    private static final By PASSWORD = By.id("password");

    public JuiceShopLoginForm(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    public void open(String baseUrl) {
        driver.get((baseUrl.endsWith("/") ? baseUrl : baseUrl + "/") + "#/login");
        wait.visible(EMAIL);
        JuiceShopOverlayHandler.dismissIfPresent(driver, wait);
    }

    /** Types the credentials and submits through the control whose id is {@code submitControlId}. */
    public void submitCredentialsThroughControlWithId(String email, String password, String submitControlId) {
        Objects.requireNonNull(submitControlId, "submitControlId is required");
        By submit = By.id(submitControlId);
        enterCredentials(email, password);
        wait.clickable(submit).click();
    }

    /** Types the credentials and submits the form with the Enter key instead of a submit control. */
    public void submitCredentialsWithEnterKey(String email, String password) {
        enterCredentials(email, password);
        driver.findElement(PASSWORD).sendKeys(Keys.ENTER);
    }

    private void enterCredentials(String email, String password) {
        wait.visible(EMAIL).clear();
        driver.findElement(EMAIL).sendKeys(email);
        driver.findElement(PASSWORD).clear();
        driver.findElement(PASSWORD).sendKeys(password);
    }
}
