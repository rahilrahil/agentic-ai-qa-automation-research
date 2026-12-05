package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;

/** Registration page; all generated values are supplied by the workflow, never embedded here. */
public final class JuiceShopRegistrationPage extends BasePage {
    private static final By EMAIL = By.id("emailControl");
    private static final By PASSWORD = By.id("passwordControl");
    private static final By REPEAT_PASSWORD = By.id("repeatPasswordControl");
    private static final By QUESTION = By.id("securityQuestionControl");
    private static final By ANSWER = By.id("securityAnswerControl");
    private static final By REGISTER = By.id("registerButton");

    public JuiceShopRegistrationPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }

    public JuiceShopRegistrationPage open(String baseUrl) {
        driver.get((baseUrl.endsWith("/") ? baseUrl : baseUrl + "/") + "#/register");
        // The first visit can show a welcome backdrop above the registration controls.
        try {
            new WebDriverWait(driver, Duration.ofSeconds(3)).until(d ->
                    d.findElements(By.cssSelector("button[aria-label='Close Welcome Banner']")).stream()
                            .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst().orElse(null)).click();
        } catch (TimeoutException ignored) {
            // Repeat visits need no welcome dismissal.
        }
        wait.visible(EMAIL);
        dismissCookieNoticeIfPresent();
        // The security questions load asynchronously and can recreate the form, erasing early input.
        openQuestionControl();
        wait.visible(By.cssSelector("mat-option"));
        driver.findElement(QUESTION).sendKeys(Keys.ESCAPE);
        return this;
    }

    public void register(String email, String password, String question, String answer) {
        fillIdentity(email, password);
        selectSecurityQuestionAndAnswer(question, answer);
        submit();
    }

    public void fillIdentity(String email, String password) {
        wait.visible(EMAIL).sendKeys(email);
        driver.findElement(PASSWORD).sendKeys(password);
        driver.findElement(REPEAT_PASSWORD).sendKeys(password);
    }

    public void selectSecurityQuestionAndAnswer(String question, String answer) {
        // The product-add confirmation snackbar can cover the lower registration controls.
        driver.findElements(By.cssSelector(".mat-mdc-snack-bar-container button")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst()
                .ifPresent(button -> {
                    try { button.click(); }
                    catch (ElementClickInterceptedException ignored) {
                        // A dialog backdrop can cover an unrelated snackbar; the question control remains usable.
                    }
                });
        openQuestionControl();
        By selectedQuestion = By.xpath("//mat-option[normalize-space()=" + quote(question) + "]");
        try {
            wait.clickable(selectedQuestion).click();
        } catch (TimeoutException firstAttempt) {
            // Angular can replace the select after its question list arrives; reopen the current control.
            openQuestionControl();
            wait.clickable(selectedQuestion).click();
        }
        driver.findElement(ANSWER).sendKeys(answer);
    }

    public void submit() {
        wait.clickable(REGISTER).click();
        wait.urlContains("#/login");
    }

    public boolean isReady() { return wait.visible(EMAIL).isDisplayed(); }

    public boolean registrationSucceeded() { return driver.getCurrentUrl().contains("#/login"); }

    private void openQuestionControl() {
        try { driver.findElement(QUESTION).click(); }
        catch (ElementClickInterceptedException intercepted) {
            wait.until(d -> d.findElements(By.cssSelector(".mat-mdc-snack-bar-container")).stream()
                    .noneMatch(org.openqa.selenium.WebElement::isDisplayed));
            driver.findElement(QUESTION).click();
        }
    }

    private String quote(String value) { return "'" + value.replace("'", "&apos;") + "'"; }
}
