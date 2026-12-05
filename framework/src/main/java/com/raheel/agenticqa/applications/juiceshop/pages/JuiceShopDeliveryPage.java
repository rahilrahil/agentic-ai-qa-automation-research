package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class JuiceShopDeliveryPage extends BasePage {
    private static final By CONTINUE = By.cssSelector("button[aria-label='Proceed to delivery method selection']");
    public JuiceShopDeliveryPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }
    public void selectStandardAndContinue() {
        driver.findElements(By.cssSelector(".mat-mdc-snack-bar-container button")).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst()
                .ifPresent(org.openqa.selenium.WebElement::click);
        wait.clickable(By.xpath("//mat-row[.//*[contains(normalize-space(),'Standard Delivery')]]")).click();
        dismissCookieNoticeIfPresent();
        wait.clickable(CONTINUE).click();
    }
}
