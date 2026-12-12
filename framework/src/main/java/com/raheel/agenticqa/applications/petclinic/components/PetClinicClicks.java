package com.raheel.agenticqa.applications.petclinic.components;

import java.time.Duration;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Clicks that first bring the element to the middle of the viewport. A control below the fold can otherwise fail
 * as "intercepted" although a person would simply scroll to it. PetClinic styles the page with smooth scrolling,
 * so the jump must be instant or the click lands while the page is still moving. Scrolling is not a recovery: it
 * never changes which element is clicked.
 */
final class PetClinicClicks {
    private PetClinicClicks() { }

    static void click(WebDriver driver, WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", element);
        element.click();
    }

    /**
     * Clicks a form's save control and returns once the browser has moved to another address. Pages are loaded
     * without waiting, so a caller that read the page straight after the click would read the form, not the result,
     * and its outcome would depend on how fast the redirect happens to be.
     */
    static void clickAndAwaitRedirect(WebDriver driver, WebElement element, int timeoutSeconds) {
        String formAddress = driver.getCurrentUrl();
        click(driver, element);
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds)).withMessage("waiting for the form to be saved")
                .until(saved -> !formAddress.equals(saved.getCurrentUrl()));
    }
}
