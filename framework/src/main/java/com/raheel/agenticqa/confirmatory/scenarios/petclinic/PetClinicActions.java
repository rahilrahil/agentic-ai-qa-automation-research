package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.applications.petclinic.components.PetClinicNavigationBar;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicOwnerForm;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicPage;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicPetForm;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicPetsSection;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicResultsTable;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicSearchForm;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicVisitForm;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.time.Duration;
import org.openqa.selenium.TimeoutException;

/**
 * The candidate actions the PetClinic scenario menus are built from. Each method performs one action against
 * the browser's current state. Whether an action helps is never decided here: the original assertion and the
 * independent oracle measure it afterwards.
 */
final class PetClinicActions {
    /** Upper bound of every "wait" action offered to the model; the study's cap on a bounded recovery. */
    static final Duration BOUNDED_WAIT = Duration.ofSeconds(10);
    private static final Duration RETRY_PAUSE = Duration.ofSeconds(1);
    private static final Duration RETRY_ATTEMPT_WAIT = Duration.ofSeconds(1);

    private PetClinicActions() { }

    static void openPath(ScenarioContext context, String path) {
        new PetClinicPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl(), path);
    }

    static void openOwnerRecord(ScenarioContext context, int ownerId) {
        openPath(context, "owners/" + ownerId);
    }

    static void openUnfilteredOwnerList(ScenarioContext context) {
        openPath(context, "owners?page=1");
    }

    static void openVetsList(ScenarioContext context) {
        openPath(context, "vets.html");
    }

    static void openHomePage(ScenarioContext context) {
        openPath(context, "");
    }

    static void openFindOwnersPage(ScenarioContext context) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
    }

    static void openAddOwnerForm(ScenarioContext context) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds()).openAddOwnerForm();
    }

    static void clickFirstPrimaryStyledControl(ScenarioContext context) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds()).clickFirstPrimaryStyledControl();
    }

    /** Enters the last name on the search page already shown and presses the control labelled "Find Owner". */
    static void searchUsingControlLabel(ScenarioContext context, String lastName) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds())
                .enterLastName(lastName).submitControlLabelled(PetClinicFlows.FIND_OWNER_LABEL);
    }

    /** Reloads the search page and repeats the original steps, including the original selector. */
    static void repeatOriginalSearchSteps(ScenarioContext context, String lastName) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds())
                .open(context.browserBaseUrl()).enterLastName(lastName).submitUsingOriginalSelector();
    }

    /** Runs the whole search once and waits up to {@code wait} for a results table. */
    static void searchAndWait(ScenarioContext context, String lastName, Duration wait) {
        PetClinicSearchForm form = new PetClinicSearchForm(context.driver(), context.timeoutSeconds());
        form.open(context.browserBaseUrl()).enterLastName(lastName).submitControlLabelled(PetClinicFlows.FIND_OWNER_LABEL);
        try {
            new PetClinicResultsTable(context.driver()).awaitPresent(wait);
        } catch (TimeoutException noResultsInTime) {
            // Starting a new navigation supersedes a response that is still on its way, so the page cannot change
            // under the assertion that follows, and a late response cannot be mistaken for a recovery.
            new PetClinicPage(context.driver(), context.timeoutSeconds()).abandonPendingNavigation();
            form.open(context.browserBaseUrl()).enterLastName(lastName);
            throw noResultsInTime;
        }
    }

    /**
     * Repeats the whole search until a results table appears or {@code cap} has passed, pausing between
     * attempts, so a short-lived outage is bridged while a persistent one is given up on at the cap.
     */
    static void retrySearchWithin(ScenarioContext context, String lastName, Duration cap) {
        long deadline = System.nanoTime() + cap.toNanos();
        while (true) {
            PetClinicSearchForm form = new PetClinicSearchForm(context.driver(), context.timeoutSeconds());
            form.open(context.browserBaseUrl()).enterLastName(lastName).submitControlLabelled(PetClinicFlows.FIND_OWNER_LABEL);
            try {
                new PetClinicResultsTable(context.driver()).awaitPresent(RETRY_ATTEMPT_WAIT);
                return;
            } catch (TimeoutException noTableYet) {
                if (System.nanoTime() >= deadline) {
                    new PetClinicPage(context.driver(), context.timeoutSeconds()).abandonPendingNavigation();
                    throw noTableYet;
                }
                pause(RETRY_PAUSE);
            }
        }
    }

    /** Opens the veterinarians page again and waits up to {@code wait} for its table. */
    static void openVetsListAndWait(ScenarioContext context, Duration wait) {
        openAndWait(context, "vets.html", wait);
    }

    /** Opens the owner's page again and waits up to {@code wait} for it. */
    static void openOwnerRecordAndWait(ScenarioContext context, int ownerId, Duration wait) {
        openAndWait(context, "owners/" + ownerId, wait);
    }

    static void restartApplicationAndSearchAgain(ScenarioContext context, String faultId, String lastName) {
        PetClinicServiceControl.restartApplication(faultId);
        searchAndWait(context, lastName, Duration.ofSeconds(context.timeoutSeconds()));
    }

    /** Reloads the owner page and repeats the original click on the pet's visit link by its link text. */
    static void repeatOriginalVisitLinkClick(ScenarioContext context, String petName, String linkText) {
        openOwnerRecord(context, 6);
        new PetClinicPetsSection(context.driver()).openVisitFormByLinkText(petName, linkText);
    }

    /** Opens the owner's page, follows the visit link of {@code petName} by its target and saves a visit. */
    static void bookVisitThroughLinkTarget(ScenarioContext context, String petName, String description) {
        openOwnerRecord(context, 6);
        new PetClinicPetsSection(context.driver()).openVisitFormByTarget(petName);
        new PetClinicVisitForm(context.driver(), context.timeoutSeconds()).describe(description).submit();
    }

    /** Opens the owner's page, follows the edit link of {@code petName} and saves the form unchanged. */
    static void submitPetEditUnchanged(ScenarioContext context, String petName) {
        openOwnerRecord(context, 6);
        new PetClinicPetsSection(context.driver()).openEditFormByTarget(petName);
        new PetClinicPetForm(context.driver(), context.timeoutSeconds()).submitUnchanged();
    }

    /** Registers a new owner with test data through the Add Owner form. */
    static void registerOwner(ScenarioContext context, String firstName, String lastName) {
        // The form is opened through the page component first so its fields belong to the new document.
        openPath(context, "owners/new");
        new PetClinicOwnerForm(context.driver(), context.timeoutSeconds())
                .register(firstName, lastName, "1 Test Way", "Madison", "6085550000");
    }

    static void clickNavigationEntryLabelled(ScenarioContext context, String label) {
        new PetClinicNavigationBar(context.driver()).clickEntryLabelled(label);
    }

    static void clickNavigationEntryLinkingTo(ScenarioContext context, String path) {
        new PetClinicNavigationBar(context.driver()).clickEntryLinkingTo(path);
    }

    /**
     * Opens {@code path} and waits up to {@code wait} for the new page. A page that comes too late is replaced by the
     * home page, the state the test was in before it asked for the page, so the failed wait leaves no healthy page behind.
     */
    private static void openAndWait(ScenarioContext context, String path, Duration wait) {
        PetClinicPage page = new PetClinicPage(context.driver(), (int) wait.toSeconds());
        try {
            page.open(context.browserBaseUrl(), path);
        } catch (TimeoutException noPageInTime) {
            page.abandonPendingNavigation();
            openHomePage(context);
            throw noPageInTime;
        }
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting", interrupted);
        }
    }
}
