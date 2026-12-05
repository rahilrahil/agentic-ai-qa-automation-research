package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

public final class JuiceShopPaymentPage extends BasePage {
    private static final By NAME = By.xpath("//mat-form-field[.//mat-label[contains(.,'Name')]]//input");
    private static final By NUMBER = By.xpath("//mat-form-field[.//mat-label[contains(.,'Card Number')]]//input");
    private static final By MONTH = By.xpath("//mat-form-field[.//mat-label[contains(.,'Expiry Month')]]//select");
    private static final By YEAR = By.xpath("//mat-form-field[.//mat-label[contains(.,'Expiry Year')]]//select");
    private static final By SUBMIT = By.cssSelector("app-payment-method #submitButton");
    private static final By CONTINUE = By.cssSelector("button[aria-label='Proceed to review']");
    public JuiceShopPaymentPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }
    public void addCardAndContinue(FrameworkConfig.JuiceShopCheckoutConfig card) {
        wait.clickable(By.xpath("//mat-expansion-panel-header[.//mat-panel-title[contains(.,'Add')]]")).click();
        wait.visible(NAME).sendKeys(card.cardHolder());
        driver.findElement(NUMBER).sendKeys(card.cardNumber());
        new Select(driver.findElement(MONTH)).selectByValue(String.valueOf(card.expiryMonth()));
        new Select(driver.findElement(YEAR)).selectByValue(String.valueOf(card.expiryYear()));
        wait.clickable(SUBMIT).click();
        org.openqa.selenium.WebElement savedCard = wait.visible(By.xpath("//mat-row[.//*[contains(.,'" + card.cardHolder() + "')]]"));
        savedCard.findElement(By.cssSelector("mat-radio-button")).click();
        new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
        dismissCookieNoticeIfPresent();
        // Material's select overlay may remain in the DOM for one render cycle; dispatching the
        // same button click after enabled-state validation preserves the application event path.
        org.openqa.selenium.WebElement continueButton = wait.visible(CONTINUE);
        wait.until(ignored -> continueButton.isEnabled());
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", continueButton);
    }
}
