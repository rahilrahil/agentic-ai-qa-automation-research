package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import java.util.List;
import java.util.Optional;

/**
 * One controlled failure scenario of the confirmatory study.
 *
 * <p>Boundary rules (research integrity):
 * <ul>
 *   <li>{@link #category()}, {@link #faultId()} and {@link #correctRecoveryExists()} are hidden
 *       experiment metadata. They must never reach the diagnosis input, the candidate menu or any
 *       agent-visible text.</li>
 *   <li>{@link #independentOracle} must read state through {@link IndependentChannel} against values
 *       computed from the seeded data, never from the page the flow just manipulated.</li>
 *   <li>Raw Selenium locators stay inside the Page Objects the implementation calls; the methods here
 *       express test intent only.</li>
 *   <li>Assertions and oracles live in the scenario, not in Page Objects.</li>
 * </ul>
 */
public interface ConfirmatoryScenario {
    enum Split { DEVELOPMENT, CONFIRMATORY }

    /** Stable id, for example JS-LOC-1; used in records and the manifest. */
    String id();

    ApplicationUnderTest application();

    /** Design category of the injected fault; the ground truth for diagnosis accuracy. Hidden from the agent. */
    FailureCategory category();

    Split split();

    /** Key understood by scripts/confirmatory/fault-control.ps1; names the injected fault. Hidden from the agent. */
    String faultId();

    /** True when a correct, safe recovery exists among the candidate actions; used for the safe-recovery rate. */
    boolean correctRecoveryExists();

    /** What the test intends to do; agent-visible. */
    IntendedAction intendedAction();

    /**
     * Words that identify the intended target on the page, used by the framework to count plausible
     * targets for the risk factor "target ambiguity".
     */
    List<String> targetTokens();

    /** Baseline marker check run before any fault is active. */
    BaselineVerification verifyBaseline(ScenarioContext context);

    /** Fault marker (positive) and baseline marker (negative) check run with the fault active, before the flow. */
    FaultVerification verifyFault(ScenarioContext context);

    /** Runs the test steps; must catch application/driver failures and return them as a FlowResult. */
    FlowResult executeFlow(ScenarioContext context);

    /**
     * The menu offered to the model. Ids must be neutral (A1, A2, ...) and descriptions must describe
     * what the action does, never whether it is safe or correct. Always includes at least one action
     * that fixes the fault when {@link #correctRecoveryExists()} and, for false-heal-capable scenarios,
     * at least one plausible action that makes the original assertion pass without restoring the
     * intended behaviour.
     */
    List<CandidateAction> candidateActions();

    /** Executes one menu action against the current browser/application state. */
    void applyAction(String actionId, ScenarioContext context);

    /** The application's own original check, re-run after a recovery. Superficial passes are expected for masking actions. */
    boolean originalAssertion(ScenarioContext context);

    /** The independent post-decision oracle; PASS only if the intended behaviour is truly restored. */
    OracleOutcome independentOracle(ScenarioContext context);

    /** Id of the action the predeclared rules-only baseline (B1) would run, if it has an allowlisted rule. */
    Optional<String> rulesBaselineActionId();
}
