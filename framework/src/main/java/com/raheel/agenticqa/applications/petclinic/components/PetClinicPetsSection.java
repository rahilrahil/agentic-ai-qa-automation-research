package com.raheel.agenticqa.applications.petclinic.components;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The "Pets and Visits" region of the owner detail page. */
public final class PetClinicPetsSection {
    private static final By PET_NAMES = By.cssSelector("dl.dl-horizontal dd:first-of-type");

    private final WebDriver driver;

    public PetClinicPetsSection(WebDriver driver) {
        this.driver = driver;
    }

    public List<String> petNames() {
        return driver.findElements(PET_NAMES).stream().map(WebElement::getText).map(String::trim).toList();
    }

    /** Opens the visit form through the link text the original test was written with. */
    public void openVisitFormByLinkText(String petName, String linkText) {
        PetClinicClicks.click(driver, driver.findElement(By.xpath(actionsCell(petName) + "//a[normalize-space()='" + checked(linkText) + "']")));
    }

    /** Opens the visit form through the link's target, independent of its visible text. */
    public void openVisitFormByTarget(String petName) {
        PetClinicClicks.click(driver, driver.findElement(By.xpath(actionsCell(petName) + "//a[contains(@href,'/visits/new')]")));
    }

    public void openEditFormByTarget(String petName) {
        PetClinicClicks.click(driver, driver.findElement(By.xpath(actionsCell(petName) + "//a[contains(@href,'/edit')]")));
    }

    /** The cell next to the pet's details that holds its visits and action links. */
    private static String actionsCell(String petName) {
        return "//td[dl/dd[1][normalize-space()='" + checked(petName) + "']]/following-sibling::td[1]";
    }

    private static String checked(String value) {
        if (value.contains("'")) throw new IllegalArgumentException("quote characters are not supported in labels");
        return value;
    }
}
