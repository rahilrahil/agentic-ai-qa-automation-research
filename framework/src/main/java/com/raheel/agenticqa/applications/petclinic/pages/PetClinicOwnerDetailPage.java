package com.raheel.agenticqa.applications.petclinic.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Spring PetClinic owner detail page — shows owner info, pets, and visit history. */
public final class PetClinicOwnerDetailPage {
    private static final By DETAIL_HEADING = By.cssSelector("h2");
    private static final By OWNER_TABLE = By.cssSelector("table.table-striped");
    private static final By EDIT_OWNER_LINK = By.linkText("Edit Owner");
    private static final By ADD_PET_LINK = By.linkText("Add New Pet");
    private static final By PETS_AND_VISITS_HEADING = By.xpath("//h2[contains(text(),'Pets and Visits')]");

    private final WebDriver driver;
    private final int timeoutSeconds;

    public PetClinicOwnerDetailPage(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeoutSeconds = timeoutSeconds;
    }

    public PetClinicOwnerDetailPage open(String baseUrl, int ownerId) {
        String base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        driver.get(base + "owners/" + ownerId);
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .until(ExpectedConditions.presenceOfElementLocated(OWNER_TABLE));
        return this;
    }

    public boolean isReady() {
        try {
            String heading = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(DETAIL_HEADING))
                    .getText();
            return "Owner Information".equals(heading);
        } catch (Exception e) {
            return false;
        }
    }

    /** True when the Edit Owner and Add New Pet action links are present. */
    public boolean hasOwnerActions() {
        return !driver.findElements(EDIT_OWNER_LINK).isEmpty()
                && !driver.findElements(ADD_PET_LINK).isEmpty();
    }

    /** True when the Pets and Visits section heading is visible. */
    public boolean hasPetsAndVisitsSection() {
        return !driver.findElements(PETS_AND_VISITS_HEADING).isEmpty();
    }
}
