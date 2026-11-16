package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import com.raheel.agenticqa.core.browser.DomEventActions;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Reusable, non-destructive product search used by Juice Shop basic flows. */
public final class ProductSearchComponent extends BaseComponent {
    private static final By SEARCH_CONTROL =
            By.cssSelector("#searchQuery button[aria-label='Open search']");
    private static final By SEARCH_INPUT = By.cssSelector("#searchQuery input");
    private final DomEventActions domEvents;

    public ProductSearchComponent(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
        this.domEvents = new DomEventActions(driver);
    }

    public void searchFor(String query) {
        wait.clickable(SEARCH_CONTROL);
        domEvents.enterTextAndSubmit(SEARCH_INPUT, query);
    }
}
