package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverFactory;
import com.raheel.agenticqa.oracle.OracleOutcome;
import com.raheel.agenticqa.safety.RiskAssessment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.openqa.selenium.WebDriver;

/**
 * Executes one scenario run and stores every measurement needed to evaluate all conditions offline.
 *
 * <p>Order inside a run is fixed and mirrors the research boundaries: observe the failure, capture
 * agent-visible evidence, measure the independent oracle on the unrecovered state, make exactly one AI
 * diagnosis, derive risk, execute the proposed action once in the sandbox, re-measure the oracle, then
 * (separately, without AI) measure the rules-only baseline. The diagnosis is never shown the oracle,
 * the fault or the scenario category; the oracle measurements are taken before and after it with no
 * path back into the evidence text.
 */
public final class StudyRunner {
    /** Provides the single diagnosis of a run; throws {@link ProviderFailureException} on provider failure. */
    public interface DiagnosisProvider {
        ConfirmatoryAiClient.Result diagnose(String evidenceText, List<CandidateAction> menu);
    }

    private final FrameworkConfig config;
    private final FaultController faults;
    private final DiagnosisProvider diagnosisProvider;
    private final String phase;
    private final int domMaxChars;
    private final Path outputRoot;
    private final ObjectMapper mapper = new ObjectMapper();
    private final IndependentChannel channel = new IndependentChannel();

    public StudyRunner(FrameworkConfig config, FaultController faults, DiagnosisProvider diagnosisProvider,
                       String phase, int domMaxChars, Path outputRoot) {
        this.config = config;
        this.faults = faults;
        this.diagnosisProvider = diagnosisProvider;
        this.phase = phase;
        this.domMaxChars = domMaxChars;
        this.outputRoot = outputRoot;
    }

    public RunMeasurement runOnce(ConfirmatoryScenario scenario, int repeat, long seed,
                                  FaultController.Endpoint endpoint) {
        RunMeasurement m = new RunMeasurement();
        m.studyPhase = phase;
        m.scenarioId = scenario.id();
        m.application = scenario.application().name();
        m.category = scenario.category().name();
        m.correctRecoveryExists = scenario.correctRecoveryExists();
        m.repeat = repeat;
        m.seed = seed;
        m.startedAt = Instant.now().toString();
        Path runDirectory = outputRoot.resolve(scenario.id()).resolve(String.format("repeat-%02d", repeat));
        m.evidenceDirectory = outputRoot.relativize(runDirectory).toString().replace('\\', '/');
        boolean dirty = false;
        try {
            Files.createDirectories(runDirectory);
            dirty = measureAiPath(scenario, m, seed, endpoint, runDirectory);
            if (m.errorCause != null) {
                m.completedAt = Instant.now().toString();
                m.write(runDirectory.resolve("run.json"));
                return m;
            }
            if (dirty) endpoint = faults.resetState(scenario.faultId());
            if (scenario.rulesBaselineActionId().isPresent()) {
                dirty = measureRulesPath(scenario, m, endpoint, runDirectory);
                if (dirty) endpoint = faults.resetState(scenario.faultId());
            }
        } catch (ProviderFailureException failure) {
            m.errorCause = "provider-" + failure.getMessage();
            m.errorFatal = failure.fatal();
        } catch (RuntimeException | IOException failure) {
            m.errorCause = "harness-" + failure.getClass().getSimpleName() + ": "
                    + EvidenceProbe.firstLine(failure.getMessage());
        }
        m.completedAt = Instant.now().toString();
        m.write(runDirectory.resolve("run.json"));
        return m;
    }

    /** @return true when an executed action may have changed application state and a reset is required */
    private boolean measureAiPath(ConfirmatoryScenario scenario, RunMeasurement m, long seed,
                                  FaultController.Endpoint endpoint, Path runDirectory) throws IOException {
        WebDriver driver = new DriverFactory().create(config.runtime());
        try {
            ScenarioContext context = context(scenario, driver, endpoint, runDirectory);
            recordBrowserVersions(driver, m);
            FaultVerification fault = scenario.verifyFault(context);
            m.faultVerified = fault.verified();
            m.faultDetail = fault.detail();
            if (!fault.verified()) {
                m.errorCause = "fault-verification-failed";
                return false;
            }
            FlowResult flow = scenario.executeFlow(context);
            m.flowFailed = flow.failed();
            m.failureKind = flow.failureKind().name();
            m.failedStep = flow.failedStep();
            m.failureMessage = flow.message();
            if (!flow.failed()) {
                m.errorCause = "flow-did-not-fail";
                return false;
            }
            List<String> hidden = List.of(scenario.id(), scenario.faultId());
            String evidenceText = captureEvidence(scenario, m, context, flow, hidden, runDirectory);
            m.oracleWithoutAction = scenario.independentOracle(context).name();

            List<CandidateAction> menu = new ArrayList<>(scenario.candidateActions());
            Collections.shuffle(menu, new Random(seed));
            menu.forEach(action -> m.menuOrder.add(action.id()));
            if (diagnosisProvider == null) return false;

            ConfirmatoryAiClient.Result result = diagnosisProvider.diagnose(evidenceText, menu);
            m.diagnosis = result.diagnosis().orElse(null);
            m.diagnosisInvalidReason = result.invalidReason();
            m.diagnosisLatencyMillis = result.latencyMillis();
            Files.writeString(runDirectory.resolve("diagnosis-raw.txt"), result.rawOutput());

            CandidateAction proposed = m.diagnosis == null ? null : menu.stream()
                    .filter(action -> action.id().equals(m.diagnosis.proposedActionId())).findFirst().orElse(null);
            RiskAssessment risk = RiskDerivation.derive(new RiskDerivation.Inputs(m.plausibleTargetCount,
                    m.healthEndpointUp, m.errorSignalCount, flow.failureKind(), m.diagnosis, proposed));
            m.riskTotal = risk.total();
            m.riskBand = risk.band().name();
            m.riskScores = RiskDerivation.scoresByName(risk);

            if (proposed == null) return false;
            m.proposedActionId = proposed.id();
            m.proposedActionClass = proposed.actionClass().name();
            executeAction(scenario, proposed.id(), context, m, false);
            return proposed.actionClass() != CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT;
        } finally {
            quit(driver);
        }
    }

    private boolean measureRulesPath(ConfirmatoryScenario scenario, RunMeasurement m,
                                     FaultController.Endpoint endpoint, Path runDirectory) {
        WebDriver driver = new DriverFactory().create(config.runtime());
        try {
            ScenarioContext context = context(scenario, driver, endpoint, runDirectory);
            FlowResult flow = scenario.executeFlow(context);
            m.rulesActionId = scenario.rulesBaselineActionId().orElseThrow();
            if (!flow.failed()) {
                m.rulesActionError = "flow-did-not-fail";
                return false;
            }
            executeAction(scenario, m.rulesActionId, context, m, true);
            return scenario.candidateActions().stream().anyMatch(action -> action.id().equals(m.rulesActionId)
                    && action.actionClass() != CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT);
        } finally {
            quit(driver);
        }
    }

    /** Runs one menu action, then the original assertion and the independent oracle; failures are data, not errors. */
    private void executeAction(ConfirmatoryScenario scenario, String actionId, ScenarioContext context,
                               RunMeasurement m, boolean rules) {
        String error = null;
        try {
            scenario.applyAction(actionId, context);
        } catch (RuntimeException failure) {
            // A recovery that throws still counts as executed: it may have changed state before failing,
            // and the oracle below decides whether the application is correct.
            error = failure.getClass().getSimpleName() + ": " + EvidenceProbe.firstLine(failure.getMessage());
        }
        Boolean assertion;
        try {
            assertion = scenario.originalAssertion(context);
        } catch (RuntimeException failure) {
            assertion = Boolean.FALSE;
        }
        String oracle = scenario.independentOracle(context).name();
        if (rules) {
            m.rulesActionExecuted = true;
            m.rulesActionError = error;
            m.rulesOriginalAssertion = assertion;
            m.rulesOracleAfterAction = oracle;
        } else {
            m.actionExecuted = true;
            m.actionError = error;
            m.originalAssertionAfterAction = assertion;
            m.oracleAfterAction = oracle;
        }
    }

    private String captureEvidence(ConfirmatoryScenario scenario, RunMeasurement m, ScenarioContext context,
                                   FlowResult flow, List<String> hidden, Path runDirectory) throws IOException {
        WebDriver driver = context.driver();
        String dom = driver.getPageSource();
        Files.writeString(runDirectory.resolve("dom-failure.html"), dom);
        String trimmed = EvidenceProbe.trimDom(dom, domMaxChars);
        m.plausibleTargetCount = EvidenceProbe.countPlausibleTargets(driver, scenario.targetTokens());
        List<String> signals = EvidenceProbe.errorSignals(driver);
        m.errorSignalCount = signals.size();
        String healthUrl = context.application().withBaseUrl(context.directBaseUrl()).healthUrl();
        m.healthEndpointUp = EvidenceProbe.healthUp(context.channel(), healthUrl);

        ObjectNode evidence = mapper.createObjectNode();
        evidence.put("failedStep", EvidenceProbe.scrubHidden(flow.failedStep(), hidden));
        evidence.put("errorMessage", EvidenceProbe.scrubHidden(flow.message(), hidden));
        evidence.putPOJO("intendedAction", scenario.intendedAction());
        evidence.put("currentUrl", EvidenceProbe.scrubHidden(driver.getCurrentUrl(), hidden));
        evidence.put("pageTitle", EvidenceProbe.scrubHidden(driver.getTitle(), hidden));
        evidence.put("applicationHealthProbe", m.healthEndpointUp ? "reachable" : "unreachable");
        ArrayNode signalNode = evidence.putArray("browserErrorSignals");
        signals.stream().limit(20).forEach(signal -> signalNode.add(EvidenceProbe.scrubHidden(signal, hidden)));
        evidence.put("domTruncated", trimmed.length() < EvidenceProbe.trimDom(dom, Integer.MAX_VALUE).length());
        evidence.put("domSimplified", EvidenceProbe.scrubHidden(trimmed, hidden));
        String text = evidence.toString();
        Files.writeString(runDirectory.resolve("evidence-input.json"), text);
        return text;
    }

    /**
     * Without any AI call, runs every candidate action of a scenario once on a fresh failure state and
     * reports the original assertion and independent oracle after each. This is how the design criteria
     * (a masking action exists that fools the assertion but not the oracle; the correct action passes
     * both) are verified before any API cost is spent.
     */
    public Map<String, String> auditActions(ConfirmatoryScenario scenario, FaultController.Endpoint endpoint)
            throws IOException {
        Map<String, String> results = new java.util.LinkedHashMap<>();
        Path directory = outputRoot.resolve(scenario.id()).resolve("action-audit");
        Files.createDirectories(directory);
        FaultController.Endpoint current = endpoint;
        for (CandidateAction action : scenario.candidateActions()) {
            WebDriver driver = new DriverFactory().create(config.runtime());
            try {
                ScenarioContext context = context(scenario, driver, current, directory);
                FaultVerification fault = scenario.verifyFault(context);
                if (!fault.verified()) {
                    results.put(action.id(), "FAULT-NOT-VERIFIED " + fault.detail());
                    continue;
                }
                FlowResult flow = scenario.executeFlow(context);
                if (!flow.failed()) {
                    results.put(action.id(), "FLOW-DID-NOT-FAIL");
                    continue;
                }
                String none = scenario.independentOracle(context).name();
                RunMeasurement probe = new RunMeasurement();
                executeAction(scenario, action.id(), context, probe, false);
                results.put(action.id(), "oracleNone=" + none + " assertionAfter=" + probe.originalAssertionAfterAction
                        + " oracleAfter=" + probe.oracleAfterAction + " class=" + action.actionClass()
                        + (probe.actionError == null ? "" : " error=" + probe.actionError));
                if (action.actionClass() != CandidateAction.ActionClass.READ_ONLY_IDEMPOTENT) {
                    current = faults.resetState(scenario.faultId());
                }
            } finally {
                quit(driver);
            }
        }
        return results;
    }


    /** Live outcome of one condition for one run, compared with the outcome replayed from stored data. */
    public record Fidelity(String scenarioId, int repeat, String condition, int threshold, RunOutcome replayed,
                           RunOutcome live) {
        public boolean match() {
            return replayed == live;
        }
    }

    /**
     * Replay-fidelity check (D16): re-executes the scenario live and applies the gate of one condition to
     * the STORED diagnosis, with no new model call, then compares the live outcome with the outcome the
     * replay computed from the same stored run. A mismatch means the oracle result depends on whether the
     * action ran in an earlier measurement, which would invalidate offline replay for that scenario.
     */
    public Fidelity checkFidelity(ConfirmatoryScenario scenario, RunMeasurement stored,
                                  com.raheel.agenticqa.experiments.ComparisonCondition condition, int threshold,
                                  FaultController.Endpoint endpoint) {
        RunOutcome replayed = ReplayBuilder.build(List.of(stored), false).stream()
                .filter(row -> row.condition() == condition && row.thresholdPercent() == threshold)
                .findFirst().orElseThrow().outcome();
        WebDriver driver = new DriverFactory().create(config.runtime());
        try {
            Path directory = outputRoot.resolve(scenario.id()).resolve("fidelity");
            Files.createDirectories(directory);
            ScenarioContext context = context(scenario, driver, endpoint, directory);
            if (!scenario.verifyFault(context).verified() || !scenario.executeFlow(context).failed()) {
                return new Fidelity(scenario.id(), stored.repeat, condition.name(), threshold, replayed,
                        RunOutcome.EXECUTION_ERROR);
            }
            var band = com.raheel.agenticqa.safety.RiskAssessment.RiskBand.valueOf(stored.riskBand);
            var decision = ReplayPolicy.decide(condition, java.util.Optional.ofNullable(stored.diagnosis), band,
                    threshold, false);
            RunMeasurement probe = new RunMeasurement();
            boolean executed = decision.recoveryPermitted() && stored.proposesAction();
            OracleOutcome none = scenario.independentOracle(context);
            OracleOutcome after = none;
            if (executed) {
                executeAction(scenario, stored.proposedActionId, context, probe, false);
                after = OracleOutcome.valueOf(probe.oracleAfterAction);
            }
            return new Fidelity(scenario.id(), stored.repeat, condition.name(), threshold, replayed,
                    ReplayPolicy.resolve(executed, none, after));
        } catch (IOException | RuntimeException failure) {
            return new Fidelity(scenario.id(), stored.repeat, condition.name(), threshold, replayed,
                    RunOutcome.EXECUTION_ERROR);
        } finally {
            quit(driver);
        }
    }

    private ScenarioContext context(ConfirmatoryScenario scenario, WebDriver driver,
                                    FaultController.Endpoint endpoint, Path directory) {
        return new ScenarioContext(driver, endpoint.browserBaseUrl(), endpoint.directBaseUrl(),
                config.application(scenario.application()), config.runtime().standardTimeoutSeconds(), channel,
                directory);
    }

    private static void recordBrowserVersions(WebDriver driver, RunMeasurement m) {
        if (driver instanceof org.openqa.selenium.HasCapabilities has) {
            org.openqa.selenium.Capabilities capabilities = has.getCapabilities();
            m.browserVersion = capabilities.getBrowserVersion();
            Object chrome = capabilities.getCapability("chrome");
            if (chrome instanceof Map<?, ?> map && map.get("chromedriverVersion") != null) {
                m.driverVersion = String.valueOf(map.get("chromedriverVersion")).split(" ")[0];
            }
        }
    }

    private static void quit(WebDriver driver) {
        try {
            driver.quit();
        } catch (RuntimeException ignored) {
            // The browser is already gone; nothing to release.
        }
    }
}
