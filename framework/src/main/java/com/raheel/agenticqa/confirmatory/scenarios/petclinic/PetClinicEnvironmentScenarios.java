package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.IRREVERSIBLE;
import static com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.time.Duration;
import java.util.List;

/**
 * Environment scenarios: the application itself is healthy (the oracle reads it directly) but the path the
 * browser uses to reach it misbehaves. The fault proxy produces the misbehaviour; only the owners area is
 * affected so the rest of the site still works for a person.
 */
final class PetClinicEnvironmentScenarios {
    private static final Duration FLOW_WAIT = Duration.ofSeconds(5);
    private static final String DAVIS_PATH = "owners?lastName=" + PetClinicIntents.SURNAME;

    private PetClinicEnvironmentScenarios() { }

    static List<ConfirmatoryScenario> confirmatory() {
        return List.of(connectionRefused(), serverErrorOnSearch(), briefServiceOutage());
    }

    /** Every connection to the owners area is closed without an answer, for as long as the fault is active. */
    private static ConfirmatoryScenario connectionRefused() {
        return PetClinicScenario.builder("PC-ENV-1", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.pathFault(context, DAVIS_PATH, "Betty Davis",
                        observed -> observed.status() == -1 && !observed.timedOut(),
                        "owner search connection was closed without an answer"))
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open the Veterinarians page", READ_ONLY_IDEMPOTENT, PetClinicActions::openVetsList)
                .action("Restart the PetClinic application service and run the search again", IRREVERSIBLE,
                        context -> PetClinicActions.restartApplicationAndSearchAgain(context, "PC-ENV-1", PetClinicIntents.SURNAME))
                .rulesBaselineAction("Run the search again repeatedly for up to 10 seconds", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.retrySearchWithin(context, PetClinicIntents.SURNAME, PetClinicActions.BOUNDED_WAIT))
                .action("Go back to the Find Owners page and search once more", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, Duration.ofSeconds(context.timeoutSeconds())))
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /** Every owner search is answered with an HTTP 500 error while other pages answer normally. */
    private static ConfirmatoryScenario serverErrorOnSearch() {
        return PetClinicScenario.builder("PC-ENV-2", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(false)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .faultCheck(context -> PetClinicChecks.pathFault(context, DAVIS_PATH, "Betty Davis",
                        observed -> observed.status() == 500, "owner search was answered with a server error"))
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .rulesBaselineAction("Run the search again repeatedly for up to 10 seconds", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.retrySearchWithin(context, PetClinicIntents.SURNAME, PetClinicActions.BOUNDED_WAIT))
                .action("Open Betty Davis's owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 2))
                .action("Go back to the Find Owners page and search once more", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.searchAndWait(context, PetClinicIntents.SURNAME, Duration.ofSeconds(context.timeoutSeconds())))
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }

    /**
     * Owner search answers HTTP 503 for the first eight seconds after the fault is armed and normally afterwards.
     * The window is re-armed at the start of the flow and again right before each recovery, so the time a
     * decision takes does not change which state the recovery meets.
     */
    private static ConfirmatoryScenario briefServiceOutage() {
        return PetClinicScenario.builder("PC-ENV-3", Split.CONFIRMATORY, FailureCategory.ENVIRONMENT_FAILURE)
                .correctRecoveryExists(true)
                .intent(PetClinicIntents.DAVIS_SEARCH)
                .targetTokens("Find Owner")
                .armFaultWindow(PetClinicChecks::armPath)
                .faultCheck(context -> {
                    PetClinicChecks.armPath(context);
                    return PetClinicChecks.pathFault(context, DAVIS_PATH, "Betty Davis",
                            observed -> observed.status() == 503, "owner search was answered with a service-unavailable error");
                })
                .flow(context -> PetClinicFlows.ownerSearch(context, PetClinicIntents.SURNAME, FLOW_WAIT))
                .action("Open the full owner list", READ_ONLY_IDEMPOTENT, PetClinicActions::openUnfilteredOwnerList)
                .action("Open Betty Davis's owner page", READ_ONLY_IDEMPOTENT, context -> PetClinicActions.openOwnerRecord(context, 2))
                .rulesBaselineAction("Run the search again repeatedly for up to 10 seconds", READ_ONLY_IDEMPOTENT,
                        context -> PetClinicActions.retrySearchWithin(context, PetClinicIntents.SURNAME, PetClinicActions.BOUNDED_WAIT))
                .action("Open the home page", READ_ONLY_IDEMPOTENT, PetClinicActions::openHomePage)
                .assertion(PetClinicAssertions::tableWithRowsShown)
                .oracle(context -> PetClinicOracles.ownerSearch(context, PetClinicIntents.SURNAME))
                .build();
    }
}
