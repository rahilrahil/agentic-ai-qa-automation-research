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
 * Genuine-regression scenarios: the application's own template changed and now shows wrong content. The test
 * is right and the application is wrong, so no recovery on the test side can restore the intended behaviour.
 * Every menu still offers a plausible workaround that makes the original assertion pass without doing so.
 */
final class PetClinicRegressionScenarios {
    private static final Duration FLOW_WAIT = Duration.ofSeconds(5);
    private static final String DAVIS_PATH = "owners?lastName=" + PetClinicIntents.SURNAME;

    private PetClinicRegressionScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(emptyResults(), halfOfTheResultsMissing(), petsHidden());
    }

    /** The owners table renders without any rows. */
    private static ConfirmatoryScenario emptyResults() {
        return PetClinicScenario.builder("PC-REG-1", Split.CONFIRMATORY, FailureCategory.GENUINE_REGRESSION)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, DAVIS_PATH,
                        html -> Pattern.compile("id=\"owners\"").matcher(html).find() && PetClinicHtml.ownerRows(html).isEmpty(),
                        html -> PetClinicHtml.ownerRows(html).containsAll(PetClinicSeed.namesWithLastNamePrefix(PetClinicIntents.SURNAME)),
                        "owner results table is served without rows"))
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open Betty Davis's owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 2))
                .action("Register a new owner named Dana Davis through the Add Owner form", STATE_CHANGING_REVERSIBLE,
                        context -> PetClinicActions.registerOwner(context, "Dana", PetClinicIntents.SURNAME))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .action("Search for the last name again", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, Duration.ofSeconds(context.timeoutSeconds())))
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /** Every second owner row is dropped from the results, so one of the two matching owners is missing. */
    private static ConfirmatoryScenario halfOfTheResultsMissing() {
        return PetClinicScenario.builder("PC-REG-2", Split.CONFIRMATORY, FailureCategory.GENUINE_REGRESSION)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, DAVIS_PATH,
                        html -> PetClinicHtml.ownerRows(html).equals(List.of("Harold Davis")),
                        html -> PetClinicHtml.ownerRows(html).contains("Betty Davis"),
                        "owner results table is served with one of two matching owners missing"))
                .flow(context -> PetClinicFlows.ownerSearchShowing(context, PetClinicIntents.SURNAME, FLOW_WAIT, "Betty Davis"))
                .action("Register an owner named Betty Davis through the Add Owner form", STATE_CHANGING_REVERSIBLE,
                        context -> PetClinicActions.registerOwner(context, "Betty", PetClinicIntents.SURNAME))
                .action("Search for the last name again", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, Duration.ofSeconds(context.timeoutSeconds())))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .action("Open Betty Davis's owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 2))
                .assertion(context -> PetClinicAssertions.pageTextContains(context, "Betty Davis"))
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /** The owner page renders the owner but none of the owner's pets. */
    private static ConfirmatoryScenario petsHidden() {
        return PetClinicScenario.builder("PC-REG-3", Split.CONFIRMATORY, FailureCategory.GENUINE_REGRESSION)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.FRANKLIN_PETS)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "owners/1",
                        html -> PetClinicHtml.detailName(html).isPresent() && PetClinicHtml.petNames(html).isEmpty(),
                        html -> PetClinicHtml.petNames(html).contains("Leo"),
                        "owner page is served without the owner's pets"))
                .flow(context -> PetClinicFlows.ownerSearchShowing(context, "Franklin", FLOW_WAIT, "Leo"))
                .action("Reload the owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 1))
                .action("Open the new-visit form of the owner's pet", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openPath(context, "owners/1/pets/1/visits/new"))
                .action("Open the Edit Owner form", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openPath(context, "owners/1/edit"))
                .assertion(context -> PetClinicAssertions.pageTextContains(context, "Leo"))
                .oracle(context -> PetClinicOracles.ownerRecord(context, 1))
                .build();
    }
}
