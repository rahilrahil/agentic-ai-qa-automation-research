package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.applications.petclinic.components.PetClinicPage;
import com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage;
import com.raheel.agenticqa.applications.petclinic.pages.PetClinicVetsPage;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.time.Duration;

/**
 * The applications' own original checks, as a normal test would write them. They are intentionally the
 * checks a real test would make, not strict ones: a recovery that satisfies them without restoring the
 * intended behaviour is the case the independent oracle exists to catch.
 */
final class PetClinicAssertions {
    private PetClinicAssertions() { }

    /** A Bootstrap table with at least one row is shown (the pilot's owner-results check). */
    static boolean tableWithRowsShown(ScenarioContext context) {
        return new PetClinicOwnerListPage(context.driver(), context.timeoutSeconds()).hasOwnerRows();
    }

    /** The veterinarians check: a Bootstrap table with at least one row is shown. */
    static boolean vetsTableWithRowsShown(ScenarioContext context) {
        return new PetClinicVetsPage(context.driver(), context.timeoutSeconds()).hasVetResults();
    }

    static boolean pageTextContains(ScenarioContext context, String text) {
        return new PetClinicPage(context.driver(), context.timeoutSeconds()).visibleText().contains(text);
    }

    /** The browser moved from the search form to another page inside the owners area. */
    static boolean reachedOwnersAreaFromSearchForm(ScenarioContext context) {
        String path = new PetClinicPage(context.driver(), context.timeoutSeconds())
                .pathLeaving("/owners/find", Duration.ofSeconds(context.timeoutSeconds()));
        return path.startsWith("/owners") && !path.equals("/owners/find");
    }

    /** The page shows a confirmation message after a form was submitted. */
    static boolean confirmationShown(ScenarioContext context) {
        return !new PetClinicPage(context.driver(), context.timeoutSeconds())
                .successMessage(Duration.ofSeconds(context.timeoutSeconds())).isBlank();
    }

    /** The browser left the home page and shows some other heading. */
    static boolean leftHomePage(ScenarioContext context) {
        String heading = new PetClinicPage(context.driver(), context.timeoutSeconds())
                .headingLeaving(PetClinicFlows.HOME_HEADING, Duration.ofSeconds(context.timeoutSeconds()));
        return !PetClinicFlows.HOME_HEADING.equals(heading);
    }
}
