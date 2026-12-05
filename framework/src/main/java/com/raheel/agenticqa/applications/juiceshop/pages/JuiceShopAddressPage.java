package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import com.raheel.agenticqa.applications.juiceshop.data.JuiceShopCheckoutData;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.Keys;

/** Address selection/create pages are kept separate to keep checkout orchestration readable. */
public final class JuiceShopAddressPage extends BasePage {
    private static final By ADD = By.cssSelector("button[aria-label='Add a new address']");
    private static final By SUBMIT = By.id("submitButton");
    private static final By CONTINUE = By.cssSelector("button[aria-label='Proceed to payment selection']");
    private static final By FIELD_COUNTRY = By.xpath("//mat-form-field[.//mat-label[contains(.,'Country')]]//input");
    private static final By FIELD_NAME = By.xpath("//mat-form-field[.//mat-label[contains(.,'Name')]]//input");
    private static final By FIELD_PHONE = By.xpath("//mat-form-field[.//mat-label[contains(.,'Mobile')]]//input");
    private static final By FIELD_ZIP = By.xpath("//mat-form-field[.//mat-label[contains(translate(.,'zip','ZIP'),'ZIP')]]//input");
    private static final By FIELD_CITY = By.xpath("//mat-form-field[.//mat-label[contains(.,'City')]]//input");
    private static final By FIELD_STATE = By.xpath("//mat-form-field[.//mat-label[contains(.,'State')]]//input");
    private static final By FIELD_ADDRESS = By.id("address");
    public JuiceShopAddressPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }
    public void createAndSelect(JuiceShopCheckoutData data) {
        wait.clickable(ADD).click();
        wait.visible(FIELD_COUNTRY).sendKeys(data.country(), Keys.ENTER);
        driver.findElement(FIELD_NAME).sendKeys(data.addressName());
        driver.findElement(FIELD_PHONE).sendKeys(data.phoneNumber());
        driver.findElement(FIELD_ZIP).sendKeys(data.postalCode());
        driver.findElement(FIELD_ADDRESS).sendKeys(data.streetAddress());
        driver.findElement(FIELD_CITY).sendKeys(data.city());
        driver.findElement(FIELD_STATE).sendKeys(data.state());
        new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ESCAPE).perform();
        driver.findElements(By.cssSelector(".mat-mdc-snack-bar-container button")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst()
                .ifPresent(org.openqa.selenium.WebElement::click);
        wait.clickable(SUBMIT).click();
        wait.visible(CONTINUE);
        // Creating an address returns to the selection page; explicitly select the new row.
        wait.clickable(By.cssSelector("mat-row")).click();
        dismissCookieNoticeIfPresent();
        wait.clickable(CONTINUE).click();
    }
}
