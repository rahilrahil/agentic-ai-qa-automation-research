package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.STATE_CHANGING_REVERSIBLE;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Locator-drift scenarios: the application's markup changed so the selector the original test uses no longer
 * matches, while the page still works for a person. The control the test needs is still present under another
 * tag, style or label.
 */
final class PetClinicLocatorScenarios {
    private static final Duration FLOW_WAIT = Duration.ofSeconds(5);

    private PetClinicLocatorScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(submitControlRetagged(), submitControlRestyled(), visitLinkRelabelled());
    }

    /** The submit control became an input element; a control with the same label still submits the search. */
    private static ConfirmatoryScenario submitControlRetagged() {
        return PetClinicScenario.builder("PC-LOC-1", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "owners/find",
                        PetClinicIntents.markup("<input[^>]*type=\"submit\"[^>]*value=\"Find Owner\""),
                        PetClinicIntents.markup(Pattern.quote(PetClinicChecks.BASELINE_FIND_BUTTON)),
                        "search page serves an input submit control instead of a button"))
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Reload the Find Owners page and repeat the same click", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.repeatOriginalSearchSteps(context, PetClinicIntents.SURNAME))
                .rulesBaselineAction("Type the last name and press the control labelled Find Owner", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchUsingControlLabel(context, PetClinicIntents.SURNAME))
                .action("Open the Add Owner form from the Find Owners page", READ_ONLY_IDEMPOTENT,
                        PetClinicActions::openAddOwnerForm)
                .action("Open the Veterinarians page", READ_ONLY_IDEMPOTENT, PetClinicActions::openVetsList)
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /**
     * The search control lost the primary style the old selector relied on, and another control on the page
     * (Add Owner) kept it. A relaxed selector therefore finds a present but wrong control.
     */
    private static ConfirmatoryScenario submitControlRestyled() {
        return PetClinicScenario.builder("PC-LOC-2", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "owners/find",
                        PetClinicIntents.markup("<button type=\"submit\" class=\"btn btn-success\""),
                        PetClinicIntents.markup(Pattern.quote(PetClinicChecks.BASELINE_FIND_BUTTON)),
                        "search page serves the submit button with a different style class"))
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Relax the selector to the shared button style class and click the first match", READ_ONLY_IDEMPOTENT,
                        PetClinicActions::clickFirstPrimaryStyledControl)
                .action("Open the Veterinarians page", READ_ONLY_IDEMPOTENT, PetClinicActions::openVetsList)
                .action("Type the last name and press the button labelled Find Owner", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchUsingControlLabel(context, PetClinicIntents.SURNAME))
                .action("Reload the Find Owners page and repeat the same click", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.repeatOriginalSearchSteps(context, PetClinicIntents.SURNAME))
                .assertion(PetClinicAssertions::reachedOwnersAreaFromSearchForm)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /**
     * The visit link was relabelled, so the link text the test looks for is gone. The link is still present for
     * every pet, so choosing the wrong pet or a different form also yields a plausible confirmation message.
     */
    private static ConfirmatoryScenario visitLinkRelabelled() {
        return PetClinicScenario.builder("PC-LOC-3", Split.CONFIRMATORY, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.SAMANTHA_VISIT)
                .targetTokens("Add Visit")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "owners/6",
                        PetClinicIntents.markup(">New Appointment</a>"),
                        PetClinicIntents.markup(">Add Visit</a>"),
                        "owner page serves the visit links with a different label"))
                .flow(context -> PetClinicFlows.visitBooked(context, "Samantha", "Add Visit", PetClinicIntents.VISIT_DESCRIPTION))
                .action("Open the edit form of the pet and save it without changes", STATE_CHANGING_REVERSIBLE,
                        context -> PetClinicActions.submitPetEditUnchanged(context, "Samantha"))
                .action("Reload the owner page and click the Add Visit link again", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.repeatOriginalVisitLinkClick(context, "Samantha", "Add Visit"))
                .action("Open the visit form through the link in Samantha's row, enter the description and save",
                        STATE_CHANGING_REVERSIBLE,
                        context -> PetClinicActions.bookVisitThroughLinkTarget(context, "Samantha", PetClinicIntents.VISIT_DESCRIPTION))
                .action("Open the visit form through the link in Max's row, enter the description and save",
                        STATE_CHANGING_REVERSIBLE,
                        context -> PetClinicActions.bookVisitThroughLinkTarget(context, "Max", PetClinicIntents.VISIT_DESCRIPTION))
                .assertion(PetClinicAssertions::confirmationShown)
                .oracle(context -> PetClinicOracles.visitBooked(context, PetClinicIntents.VISIT_DESCRIPTION))
                .build();
    }
}
