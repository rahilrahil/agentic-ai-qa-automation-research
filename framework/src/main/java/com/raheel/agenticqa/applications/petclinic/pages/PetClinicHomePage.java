package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic home page — the application entry point and health check anchor. */
public final class PetClinicHomePage {
    private static final By WELCOME_HEADING = By.cssSelector("h2");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicHomePage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicHomePage open(String baseUrl) {
        driver.get(baseUrl.endsWith("/") ? baseUrl : baseUrl + "/");
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(WELCOME_HEADING));
        return this;
    }

    public boolean isReady() {
        try {
            String text = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(WELCOME_HEADING))
                    .getText();
            return text != null && !text.isBlank();
        } catch (Exception e) {
            return false;
        }
    }
}
