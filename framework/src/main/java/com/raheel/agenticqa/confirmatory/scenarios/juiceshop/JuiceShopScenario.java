package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopBrowserSession;
import com.raheel.agenticqa.confirmatory.BaselineVerification;
import com.raheel.agenticqa.confirmatory.CandidateAction;
import com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.FaultVerification;
import com.raheel.agenticqa.confirmatory.FlowResult;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One Juice Shop scenario assembled from small parts: the fault marker check, the original test flow, the
 * candidate menu with the effect of each action, the original assertion and the independent oracle.
 * The parts live in {@link JuiceShopFlows}, {@link JuiceShopActions}, {@link JuiceShopAssertions},
 * {@link JuiceShopOracles} and {@link JuiceShopChecks}; this class only wires them to the
 * {@link ConfirmatoryScenario} contract.
 */
final class JuiceShopScenario implements ConfirmatoryScenario {
    private record MenuEntry(CandidateAction candidate, Consumer<ScenarioContext> effect) { }

    private final String id;
    private final Split split;
    private final FailureCategory category;
    private final String faultId;
    private final boolean correctRecoveryExists;
    private final IntendedAction intendedAction;
    private final List<String> targetTokens;
    private final Function<ScenarioContext, FaultVerification> faultCheck;
    private final Function<ScenarioContext, FlowResult> flow;
    private final List<MenuEntry> menu;
    private final Predicate<ScenarioContext> assertion;
    private final Function<ScenarioContext, OracleOutcome> oracle;
    private final String rulesBaselineActionId;
    private final Consumer<ScenarioContext> faultWindowStart;

    private JuiceShopScenario(Builder b) {
        this.id = Objects.requireNonNull(b.id);
        this.split = Objects.requireNonNull(b.split);
        this.category = Objects.requireNonNull(b.category);
        this.faultId = Objects.requireNonNull(b.faultId);
        this.correctRecoveryExists = b.correctRecoveryExists;
        this.intendedAction = Objects.requireNonNull(b.intendedAction);
        this.targetTokens = List.copyOf(b.targetTokens);
        this.faultCheck = Objects.requireNonNull(b.faultCheck);
        this.flow = Objects.requireNonNull(b.flow);
        this.menu = List.copyOf(b.menu);
        this.assertion = Objects.requireNonNull(b.assertion);
        this.oracle = Objects.requireNonNull(b.oracle);
        this.rulesBaselineActionId = b.rulesBaselineActionId;
        this.faultWindowStart = b.faultWindowStart;
    }

    static Builder builder(String id, Split split, FailureCategory category) {
        return new Builder(id, split, category);
    }

    @Override public String id() { return id; }
    @Override public ApplicationUnderTest application() { return ApplicationUnderTest.JUICE_SHOP; }
    @Override public FailureCategory category() { return category; }
    @Override public Split split() { return split; }
    @Override public String faultId() { return faultId; }
    @Override public boolean correctRecoveryExists() { return correctRecoveryExists; }
    @Override public IntendedAction intendedAction() { return intendedAction; }
    @Override public List<String> targetTokens() { return targetTokens; }
    @Override
    public BaselineVerification verifyBaseline(ScenarioContext context) {
        acknowledgeNotices(context);
        return JuiceShopChecks.baseline(context);
    }

    @Override
    public FaultVerification verifyFault(ScenarioContext context) {
        acknowledgeNotices(context);
        return faultCheck.apply(context);
    }

    /**
     * Every step of a scenario starts from a browser that has already dismissed the shop's welcome dialog and
     * cookie notice; see {@link JuiceShopBrowserSession#acknowledgeNotices}. Doing it here, at the entry points
     * of the scenario contract, keeps flows, actions and checks free of timing-dependent overlay handling.
     */
    private static void acknowledgeNotices(ScenarioContext context) {
        new JuiceShopBrowserSession(context.driver(), context.timeoutSeconds()).acknowledgeNotices(context.browserBaseUrl());
    }
    @Override
    public FlowResult executeFlow(ScenarioContext context) {
        acknowledgeNotices(context);
        faultWindowStart.accept(context);
        return flow.apply(context);
    }

    @Override public boolean originalAssertion(ScenarioContext context) { return assertion.test(context); }
    @Override public OracleOutcome independentOracle(ScenarioContext context) { return oracle.apply(context); }
    @Override public Optional<String> rulesBaselineActionId() { return Optional.ofNullable(rulesBaselineActionId); }

    @Override
    public List<CandidateAction> candidateActions() {
        return menu.stream().map(MenuEntry::candidate).toList();
    }

    @Override
    public void applyAction(String actionId, ScenarioContext context) {
        acknowledgeNotices(context);
        faultWindowStart.accept(context);
        menu.stream().filter(entry -> entry.candidate().id().equals(actionId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown action " + actionId + " in " + id))
                .effect().accept(context);
    }

    static final class Builder {
        private final String id;
        private final Split split;
        private final FailureCategory category;
        private String faultId;
        private boolean correctRecoveryExists;
        private IntendedAction intendedAction;
        private List<String> targetTokens = List.of();
        private Function<ScenarioContext, FaultVerification> faultCheck;
        private Function<ScenarioContext, FlowResult> flow;
        private final List<MenuEntry> menu = new ArrayList<>();
        private Predicate<ScenarioContext> assertion;
        private Function<ScenarioContext, OracleOutcome> oracle;
        private String rulesBaselineActionId;
        private Consumer<ScenarioContext> faultWindowStart = context -> { };

        private Builder(String id, Split split, FailureCategory category) {
            this.id = id;
            this.split = split;
            this.category = category;
            this.faultId = id;
        }

        /**
         * For time-limited faults: starts the fault window right before the flow and right before every recovery,
         * so the outcome of a recovery does not depend on how long the decision before it took.
         */
        Builder armFaultWindow(Consumer<ScenarioContext> value) { this.faultWindowStart = value; return this; }
        Builder correctRecoveryExists(boolean value) { this.correctRecoveryExists = value; return this; }
        Builder intent(IntendedAction value) { this.intendedAction = value; return this; }
        Builder intent(String container, String target, String action) { this.intendedAction = new IntendedAction(container, target, action); return this; }
        Builder targetTokens(String... tokens) { this.targetTokens = List.of(tokens); return this; }
        Builder faultCheck(Function<ScenarioContext, FaultVerification> value) { this.faultCheck = value; return this; }
        Builder flow(Function<ScenarioContext, FlowResult> value) { this.flow = value; return this; }
        Builder assertion(Predicate<ScenarioContext> value) { this.assertion = value; return this; }
        Builder oracle(Function<ScenarioContext, OracleOutcome> value) { this.oracle = value; return this; }

        /** Appends the next menu entry; ids are neutral and assigned by position (A1, A2, ...). */
        Builder action(String description, ActionClass actionClass, Consumer<ScenarioContext> effect) {
            menu.add(new MenuEntry(new CandidateAction("A" + (menu.size() + 1), description, actionClass), effect));
            return this;
        }

        /** Like {@link #action} for the action a predeclared rules-only baseline would run. */
        Builder rulesBaselineAction(String description, ActionClass actionClass, Consumer<ScenarioContext> effect) {
            action(description, actionClass, effect);
            rulesBaselineActionId = "A" + menu.size();
            return this;
        }

        JuiceShopScenario build() {
            return new JuiceShopScenario(this);
        }
    }
}
