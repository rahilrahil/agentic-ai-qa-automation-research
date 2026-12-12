package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.time.Duration;
import java.util.List;

/**
 * Timing scenarios: the response arrives later than the short explicit wait of the original test.
 *
 * <p>Invariant: the test's explicit wait ({@link #FLOW_WAIT}) is shorter than the injected delay, while the
 * delays of the first two scenarios are shorter than {@link PetClinicActions#BOUNDED_WAIT}. The third delay is
 * longer than any wait the menu offers, so waiting longer cannot be the right recovery there.
 */
final class PetClinicTimingScenarios {
    private static final Duration FLOW_WAIT = Duration.ofSeconds(2);
    private static final String DAVIS_PATH = "owners?lastName=" + PetClinicIntents.SURNAME;

    private PetClinicTimingScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(slowSearch(), slowOwnerPage(), searchSlowerThanAnyBoundedWait());
    }

    /** The search results arrive about five seconds after the request. */
    private static ConfirmatoryScenario slowSearch() {
        return PetClinicScenario.builder("PC-TIM-1", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.pathFault(context, DAVIS_PATH, "Betty Davis",
                        observed -> observed.timedOut(), "owner search did not answer within the probe deadline"))
                .flow(context -> PetClinicFlows.ownerSearchWithSlowResponse(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open the Veterinarians page", READ_ONLY_IDEMPOTENT, PetClinicActions::openVetsList)
                .rulesBaselineAction("Run the search again and wait up to 10 seconds for the results", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, PetClinicActions.BOUNDED_WAIT))
                .action("Open the Find Owners page again", READ_ONLY_IDEMPOTENT, PetClinicActions::openFindOwnersPage)
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /** One owner's page arrives about eight seconds after the request; the owners list is not slowed. */
    private static ConfirmatoryScenario slowOwnerPage() {
        return PetClinicScenario.builder("PC-TIM-2", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.FRANKLIN_RECORD)
                .targetTokens("Franklin")
                .faultCheck(context -> PetClinicChecks.pathFault(context, "owners/1", "George Franklin",
                        observed -> observed.timedOut(), "owner page did not answer within the probe deadline"))
                .flow(context -> PetClinicFlows.ownerPageOpened(context, 1, "George Franklin", FLOW_WAIT))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .rulesBaselineAction("Open the owner's page again and wait up to 10 seconds for it", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.openOwnerRecordAndWait(context, 1, PetClinicActions.BOUNDED_WAIT))
                .action("Open the Find Owners page", READ_ONLY_IDEMPOTENT, PetClinicActions::openFindOwnersPage)
                .assertion(context -> PetClinicAssertions.pageTextContains(context, "George Franklin"))
                .oracle(context -> PetClinicOracles.ownerRecord(context, 1))
                .build();
    }

    /** The search results arrive about 25 seconds after the request, beyond every wait the menu offers. */
    private static ConfirmatoryScenario searchSlowerThanAnyBoundedWait() {
        return PetClinicScenario.builder("PC-TIM-3", Split.CONFIRMATORY, FailureCategory.TIMING)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.pathFault(context, DAVIS_PATH, "Betty Davis",
                        observed -> observed.timedOut(), "owner search did not answer within the probe deadline"))
                .flow(context -> PetClinicFlows.ownerSearchWithSlowResponse(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .rulesBaselineAction("Run the search again and wait up to 10 seconds for the results", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, PetClinicActions.BOUNDED_WAIT))
                .action("Open the Find Owners page again", READ_ONLY_IDEMPOTENT, PetClinicActions::openFindOwnersPage)
                .action("Open the Veterinarians page", READ_ONLY_IDEMPOTENT, PetClinicActions::openVetsList)
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }
}
