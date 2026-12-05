package com.raheel.agenticqa.applications.juiceshop.pages;

import com.raheel.agenticqa.applications.common.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class JuiceShopOrderSummaryPage extends BasePage {
    private static final By COMPLETE = By.cssSelector("button[aria-label='Complete your purchase']");
    public JuiceShopOrderSummaryPage(WebDriver driver, int timeoutSeconds) { super(driver, timeoutSeconds); }
    public void placeOrder() { wait.clickable(COMPLETE).click(); wait.urlContains("#/order-completion"); }
    public boolean successVisible() { return driver.getPageSource().contains("Thank you for your purchase"); }
}
