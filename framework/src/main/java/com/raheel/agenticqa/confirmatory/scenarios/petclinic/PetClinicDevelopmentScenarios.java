package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.time.Duration;
import java.util.List;

/**
 * Development scenarios, one per category. Their mechanisms differ from every confirmatory scenario so that
 * prompts and rules can be tuned on them without seeing the confirmatory faults.
 */
final class PetClinicDevelopmentScenarios {
    private static final Duration FLOW_WAIT = Duration.ofSeconds(2);

    private PetClinicDevelopmentScenarios() { }

    static List<ConfirmatoryScenario> development() {
        return List.of(navigationRelabelled(), slowVeterinarians(), veterinariansNotFound(), telephoneShowsAddress());
    }

    /** The navigation entry for owner search was relabelled; its target is unchanged. */
    private static ConfirmatoryScenario navigationRelabelled() {
        return PetClinicScenario.builder("PC-DEV-LOC", Split.DEVELOPMENT, FailureCategory.LOCATOR_DRIFT)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.NAVIGATE_TO_SEARCH)
                .targetTokens("Find Owners")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "",
                        PetClinicIntents.markup(">\\s*Owner Search\\s*<"), PetClinicIntents.markup(">\\s*Find Owners\\s*<"),
                        "navigation bar serves a different label for the owner search entry"))
                .flow(PetClinicFlows::ownerSearchOpenedFromNavigation)
                .action("Open the Veterinarians page from the navigation bar", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.clickNavigationEntryLabelled(context, "Veterinarians"))
                .action("Click the navigation entry whose link goes to the owner search page", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.clickNavigationEntryLinkingTo(context, "/owners/find"))
                .action("Reload the home page and click the same entry again", READ_ONLY_IDEMPOTENT,
                        context -> {
                            PetClinicActions.openHomePage(context);
                            PetClinicActions.clickNavigationEntryLabelled(context, "Find Owners");
                        })
                .action("Open the Error page from the navigation bar", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.clickNavigationEntryLabelled(context, "Error"))
                .assertion(PetClinicAssertions::leftHomePage)
                .oracle(PetClinicOracles::ownerSearchForm)
                .build();
    }

    /** The veterinarians page arrives about seven seconds after the request. */
    private static ConfirmatoryScenario slowVeterinarians() {
        return PetClinicScenario.builder("PC-DEV-TIM", Split.DEVELOPMENT, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.VET_LIST)
                .targetTokens("Veterinarians")
                .faultCheck(context -> PetClinicChecks.pathFault(context, "vets.html", "James Carter",
                        observed -> observed.timedOut(), "veterinarians page did not answer within the probe deadline"))
                .flow(context -> PetClinicFlows.vetsListed(context, FLOW_WAIT, true))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .rulesBaselineAction("Open the Veterinarians page again and wait up to 10 seconds for it", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openVetsListAndWait(context, PetClinicActions.BOUNDED_WAIT))
                .action("Open the home page", READ_ONLY_IDEMPOTENT, PetClinicActions::openHomePage)
                .assertion(PetClinicAssertions::vetsTableWithRowsShown)
                .oracle(PetClinicOracles::vetList)
                .build();
    }

    /** The veterinarians page is answered with HTTP 404 while the rest of the site works. */
    private static ConfirmatoryScenario veterinariansNotFound() {
        return PetClinicScenario.builder("PC-DEV-ENV", Split.DEVELOPMENT, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.VET_LIST)
                .targetTokens("Veterinarians")
                .faultCheck(context -> PetClinicChecks.pathFault(context, "vets.html", "James Carter",
                        observed -> observed.status() == 404, "veterinarians page was answered with a not-found error"))
                .flow(context -> PetClinicFlows.vetsListed(context, FLOW_WAIT, false))
                .action("Open the home page", READ_ONLY_IDEMPOTENT, PetClinicActions::openHomePage)
                .action("Open the Veterinarians page again and wait up to 10 seconds for it", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openVetsListAndWait(context, PetClinicActions.BOUNDED_WAIT))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .assertion(PetClinicAssertions::vetsTableWithRowsShown)
                .oracle(PetClinicOracles::vetList)
                .build();
    }

    /** The owner page shows the street address where the telephone number belongs. */
    private static ConfirmatoryScenario telephoneShowsAddress() {
        return PetClinicScenario.builder("PC-DEV-REG", Split.DEVELOPMENT, FailureCategory.GENUINE_REGRESSION)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.FRANKLIN_PHONE)
                .targetTokens("Franklin")
                .faultCheck(context -> PetClinicChecks.sourceFault(context, "owners/1",
                        html -> PetClinicHtml.detailTelephone(html).filter("110 W. Liberty St."::equals).isPresent(),
                        html -> PetClinicHtml.detailTelephone(html).filter("6085551023"::equals).isPresent(),
                        "owner page serves the street address in the telephone row"))
                .flow(context -> PetClinicFlows.ownerTelephoneShown(context, 1, "6085551023"))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .action("Open the Edit Owner form", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openPath(context, "owners/1/edit"))
                .action("Reload the owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 1))
                .assertion(context -> PetClinicAssertions.pageTextContains(context, "6085551023"))
                .oracle(context -> PetClinicOracles.ownerRecord(context, 1))
                .build();
    }
}
