package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.applications.petclinic.components.PetClinicNavigationBar;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicLateTimeoutException;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicPage;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicPetsSection;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicResultsTable;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicSearchForm;
import com.raheel.agenticqa.applications.petclinic.components.PetClinicVisitForm;
import com.raheel.agenticqa.applications.petclinic.pages.PetClinicVetsPage;
import com.raheel.agenticqa.confirmatory.EvidenceProbe;
import com.raheel.agenticqa.confirmatory.FlowResult;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * The test steps of the PetClinic scenarios, written exactly as the original (pre-fault) test would run them.
 * Step names describe test intent only: they are agent-visible failure evidence and must not hint at a cause.
 */
final class PetClinicFlows {
    static final String FIND_OWNER_LABEL = "Find Owner";
    static final String HOME_HEADING = "Welcome";

    /** Records which step is running so a failure can be reported against it. */
    private static final class Steps {
        private String current = "Start the test";

        void begin(String name) {
            current = name;
        }
    }

    private PetClinicFlows() { }

    /**
     * Runs {@code body}; any Selenium or assertion failure becomes the FlowResult of the step that was running.
     *
     * <p>A response that arrives after the step's wait limit has already replaced the page the test was on when the
     * limit expired. {@code stateAtTimeout} puts that page back, so the evidence and the state the recovery acts on
     * are the ones the failing test left, not the healthy page that arrived too late.
     *
     * <p>When {@code responseMayBeDelayed}, every timeout restores that page, not only a late one: a response that is
     * still on its way must not be allowed to arrive during diagnosis, and starting a new navigation supersedes it
     * even when cancelling the old one did not take effect yet. Where responses are immediate the failing page
     * (for example a browser error page) is the evidence and is left untouched.
     */
    private static FlowResult run(ScenarioContext context, String lastStep, boolean responseMayBeDelayed,
                                  Runnable stateAtTimeout, Consumer<Steps> body) {
        Steps steps = new Steps();
        try {
            body.accept(steps);
            return FlowResult.passed(lastStep);
        } catch (RuntimeException | AssertionError failure) {
            new PetClinicPage(context.driver(), context.timeoutSeconds()).abandonPendingNavigation();
            boolean timedOut = failure instanceof org.openqa.selenium.TimeoutException;
            if (failure instanceof PetClinicLateTimeoutException || (responseMayBeDelayed && timedOut)) stateAtTimeout.run();
            return FlowResult.failed(FlowResult.classify(failure), steps.current, EvidenceProbe.firstLine(failure.getMessage()));
        }
    }

    /** Search for owners by last name and expect at least one result row. */
    static FlowResult ownerSearch(ScenarioContext context, String lastName, Duration tableWait) {
        return ownerSearch(context, lastName, tableWait, false);
    }

    /** As {@link #ownerSearch(ScenarioContext, String, Duration)} for a search whose response may arrive after the wait limit. */
    static FlowResult ownerSearchWithSlowResponse(ScenarioContext context, String lastName, Duration tableWait) {
        return ownerSearch(context, lastName, tableWait, true);
    }

    private static FlowResult ownerSearch(ScenarioContext context, String lastName, Duration tableWait, boolean slow) {
        return ownerSearch(context, lastName, tableWait, slow, "Check the owner results", page -> {
            if (new PetClinicResultsTable(context.driver()).ownerNames().isEmpty()) {
                throw new AssertionError("expected at least one owner in the results but the table has none");
            }
        });
    }

    /** Search for owners by last name and expect {@code expectedText} to be shown on the results page. */
    static FlowResult ownerSearchShowing(ScenarioContext context, String lastName, Duration tableWait, String expectedText) {
        return ownerSearch(context, lastName, tableWait, false, "Check the owner results", page -> {
            if (!page.visibleText().contains(expectedText)) throw new AssertionError("expected '" + expectedText + "' in the results");
        });
    }

    private static FlowResult ownerSearch(ScenarioContext context, String lastName, Duration tableWait, boolean slow,
                                          String checkStep, Consumer<PetClinicPage> check) {
        return run(context, checkStep, slow, () -> restoreSearchPage(context, lastName), steps -> {
            PetClinicSearchForm form = new PetClinicSearchForm(context.driver(), context.timeoutSeconds());
            steps.begin("Open the Find Owners page");
            form.open(context.browserBaseUrl());
            steps.begin("Enter the last name");
            form.enterLastName(lastName);
            steps.begin("Submit the owner search");
            form.submitUsingOriginalSelector();
            steps.begin("Wait for the owner results table");
            new PetClinicResultsTable(context.driver()).awaitPresent(tableWait);
            steps.begin(checkStep);
            check.accept(new PetClinicPage(context.driver(), context.timeoutSeconds()));
        });
    }

    /** Open one owner's page and expect the owner's name on it. */
    static FlowResult ownerPageOpened(ScenarioContext context, int ownerId, String ownerName, Duration pageWait) {
        return run(context, "Check the owner's name", true, () -> restoreHomePage(context), steps -> {
            steps.begin("Open the home page");
            new PetClinicPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl(), "");
            steps.begin("Open the owner's page");
            PetClinicPage page = new PetClinicPage(context.driver(), (int) pageWait.toSeconds());
            page.open(context.browserBaseUrl(), "owners/" + ownerId);
            steps.begin("Check the owner's name");
            if (!page.visibleText().contains(ownerName)) throw new AssertionError("expected owner '" + ownerName + "' on the page");
        });
    }

    /** Open one owner's page and expect the owner's telephone number on it. */
    static FlowResult ownerTelephoneShown(ScenarioContext context, int ownerId, String telephone) {
        return run(context, "Check the owner's telephone number", false, () -> { }, steps -> {
            steps.begin("Open the owner's page");
            PetClinicPage page = new PetClinicPage(context.driver(), context.timeoutSeconds());
            page.open(context.browserBaseUrl(), "owners/" + ownerId);
            steps.begin("Check the owner's telephone number");
            if (!page.visibleText().contains(telephone)) throw new AssertionError("expected telephone '" + telephone + "' on the page");
        });
    }

    /** Book a visit for one pet of owner 6 through the pet's "Add Visit" link and expect the confirmation message. */
    static FlowResult visitBooked(ScenarioContext context, String petName, String linkText, String description) {
        return run(context, "Check the booking confirmation", false, () -> { }, steps -> {
            steps.begin("Open the owner's page");
            new PetClinicPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl(), "owners/6");
            steps.begin("Open the visit form for the pet");
            new PetClinicPetsSection(context.driver()).openVisitFormByLinkText(petName, linkText);
            steps.begin("Enter the visit description");
            new PetClinicVisitForm(context.driver(), context.timeoutSeconds()).describe(description).submit();
            steps.begin("Check the booking confirmation");
            if (new PetClinicPage(context.driver(), context.timeoutSeconds())
                    .successMessage(Duration.ofSeconds(context.timeoutSeconds())).isBlank()) {
                throw new AssertionError("expected a confirmation message after submitting the visit");
            }
        });
    }

    /** Open the veterinarians list and expect rows; {@code slow} when the response may arrive after the wait limit. */
    static FlowResult vetsListed(ScenarioContext context, Duration tableWait, boolean slow) {
        return run(context, "Check the veterinarians are listed", slow, () -> restoreHomePage(context), steps -> {
            steps.begin("Open the home page");
            new PetClinicPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl(), "");
            steps.begin("Open the Veterinarians list");
            new PetClinicPage(context.driver(), (int) tableWait.toSeconds()).open(context.browserBaseUrl(), "vets.html");
            PetClinicVetsPage vets = new PetClinicVetsPage(context.driver(), (int) tableWait.toSeconds());
            steps.begin("Check the veterinarians are listed");
            if (!vets.hasVetResults()) throw new AssertionError("expected at least one veterinarian in the list");
        });
    }

    /** From the home page, open owner search through the navigation bar and expect a new page heading. */
    static FlowResult ownerSearchOpenedFromNavigation(ScenarioContext context) {
        return run(context, "Check the page that was opened", false, () -> { }, steps -> {
            PetClinicPage page = new PetClinicPage(context.driver(), context.timeoutSeconds());
            steps.begin("Open the home page");
            page.open(context.browserBaseUrl(), "");
            steps.begin("Open Find Owners from the navigation bar");
            new PetClinicNavigationBar(context.driver()).clickEntryLabelled("Find Owners");
            steps.begin("Check the page that was opened");
            String heading = page.headingLeaving(HOME_HEADING, Duration.ofSeconds(context.timeoutSeconds()));
            if (HOME_HEADING.equals(heading)) throw new AssertionError("expected navigation away from the home page");
        });
    }

    private static void restoreSearchPage(ScenarioContext context, String lastName) {
        new PetClinicSearchForm(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl()).enterLastName(lastName);
    }

    private static void restoreHomePage(ScenarioContext context) {
        new PetClinicPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl(), "");
    }
}
