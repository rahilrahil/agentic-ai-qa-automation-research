package com.raheel.agenticqa.applications.petclinic.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** The top navigation bar shown on every PetClinic page. */
public final class PetClinicNavigationBar {
    private final WebDriver driver;

    public PetClinicNavigationBar(WebDriver driver) {
        this.driver = driver;
    }

    /** Clicks the navigation entry with exactly this visible text. */
    public void clickEntryLabelled(String label) {
        PetClinicClicks.click(driver, driver.findElement(By.xpath("//a[contains(@class, 'nav-link')][normalize-space(.)='" + label + "']")));
    }

    /** Clicks the navigation entry that links to {@code path}, independent of its visible text. */
    public void clickEntryLinkingTo(String path) {
        PetClinicClicks.click(driver, driver.findElement(By.cssSelector("a.nav-link[href='" + path + "']")));
    }
}
