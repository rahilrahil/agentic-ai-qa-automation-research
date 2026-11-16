package com.raheel.agenticqa.applications.common;

import com.raheel.agenticqa.core.browser.UiWait;
import org.openqa.selenium.WebDriver;

import java.util.Objects;

/** Base for small reusable visible regions such as navigation, forms, tables and product grids. */
public abstract class BaseComponent {
    protected final WebDriver driver;
    protected final UiWait wait;

    protected BaseComponent(WebDriver driver, int timeoutSeconds) {
        this.driver = Objects.requireNonNull(driver, "driver is required");
        this.wait = new UiWait(driver, timeoutSeconds);
    }
}

