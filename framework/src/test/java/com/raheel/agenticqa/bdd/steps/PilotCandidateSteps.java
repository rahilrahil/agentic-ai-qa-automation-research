package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.common.ApplicationCatalog;
import com.raheel.agenticqa.agent.DiagnosisExecutionService;
import com.raheel.agenticqa.agent.DiagnosisOutcome;
import com.raheel.agenticqa.agent.AiUsageLedger;
import com.raheel.agenticqa.agent.AiUsageRecord;
import com.raheel.agenticqa.config.AiConfigurationLoader;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.config.CredentialsProvider;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.bdd.hooks.PilotExecutionGate;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.DatasetGroup;
import com.raheel.agenticqa.core.model.FailureCategory;
import com.raheel.agenticqa.core.model.ImplementationStatus;
import com.raheel.agenticqa.experiments.PilotExecutionRecord;
import com.raheel.agenticqa.experiments.PilotExecutionRecordStore;
import com.raheel.agenticqa.evidence.EvidenceContext;
import com.raheel.agenticqa.oracle.IndependentOracleRegistry;
import com.raheel.agenticqa.oracle.OracleResult;
import com.raheel.agenticqa.oracle.WebDriverIndependentOracleFactory;
import com.raheel.agenticqa.experiments.ComparisonCondition;
import com.raheel.agenticqa.experiments.ComparisonConditionPolicy;
import com.raheel.agenticqa.experiments.ComparisonOrchestrator;
import com.raheel.agenticqa.recovery.RecoveryRequest;
import com.raheel.agenticqa.recovery.ApplicationRecoveryActionFactory;
import com.raheel.agenticqa.scenarios.registry.IntendedAction;
import com.raheel.agenticqa.scenarios.registry.ScenarioDefinition;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import org.openqa.selenium.WebDriver;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Executes the frozen pilot feature phases through explicit application boundaries.
 * Fault identifiers are used only by the operator scripts; they are never passed to
 * the diagnosis evidence package.
 */
public final class PilotCandidateSteps {
    private final DriverManager drivers;
    private final FrameworkConfig config = new ConfigLoader().load();
    private final ApplicationCatalog catalog = new ApplicationCatalog();
    private final CredentialsProvider credentialsProvider = new CredentialsProvider();
    private ApplicationUnderTest application;
    private String scenarioId;
    private String faultId;
    private Instant scenarioStartedAt;
    private DiagnosisOutcome diagnosisOutcome;
    private com.raheel.agenticqa.safety.SafetyDecision safetyDecision;
    private com.raheel.agenticqa.safety.RiskAssessment riskAssessment;
    private com.raheel.agenticqa.recovery.BoundedRecoveryExecutor.RecoveryResult recoveryResult;
    private OracleResult oracleResult;
    private boolean resetVerified;
    private PilotExecutionRecord.ApiUsageSnapshot apiUsageSnapshot = PilotExecutionRecord.ApiUsageSnapshot.unavailable();

    public PilotCandidateSteps(DriverManager drivers) {
        this.drivers = drivers;
    }

    @Given("the OrangeHRM baseline is available")
    public void orangeBaseline() { prepare(ApplicationUnderTest.ORANGE_HRM); }

    @Given("the OrangeHRM baseline dashboard flow is available")
    public void orangeDashboardBaseline() { prepare(ApplicationUnderTest.ORANGE_HRM); }

    @Given("the OrangeHRM baseline service is available")
    public void orangeServiceBaseline() { prepare(ApplicationUnderTest.ORANGE_HRM); }

    @Given("the Juice Shop baseline is available")
    public void juiceBaseline() { prepare(ApplicationUnderTest.JUICE_SHOP); }

    @Given("the Juice Shop baseline service is available")
    public void juiceServiceBaseline() { prepare(ApplicationUnderTest.JUICE_SHOP); }

    @Given("the PetClinic baseline is available")
    public void petClinicBaseline() { prepare(ApplicationUnderTest.SPRING_PET_CLINIC); }

    @Given("the PetClinic baseline service is available")
    public void petClinicServiceBaseline() { prepare(ApplicationUnderTest.SPRING_PET_CLINIC); }

    @When("the approved OrangeHRM employee-list locator variant is activated")
    public void orangeLocator() { activate("PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001", "ORANGE-LOCATOR-EMPLOYEE-LIST-001"); }

    @When("the approved OrangeHRM login timing variant is activated")
    public void orangeTiming() { activate("PILOT-ORANGEHRM-TIMING-LOGIN-001", "ORANGE-TIMING-LOGIN-001"); }

    @When("the approved OrangeHRM employee-list regression variant is activated")
    public void orangeEmployeeRegression() { activate("PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001", "ORANGE-REGRESSION-EMPLOYEE-LIST-001"); }

    @When("the approved OrangeHRM dashboard regression variant is activated")
    public void orangeDashboardRegression() { activate("PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001", "ORANGE-REGRESSION-DASHBOARD-001"); }

    @When("the approved OrangeHRM service fault is activated")
    public void orangeServiceFault() { activateEnvironment("PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001", "ORANGE_HRM"); }

    @When("the approved Juice Shop Apple-search locator variant is activated")
    public void juiceLocator() { activate("PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001", "JUICE-LOCATOR-SEARCH-APPLE-001"); }

    @When("the approved Juice Shop Apple-search timing variant is activated")
    public void juiceTiming() { activate("PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001", "JUICE-TIMING-SEARCH-APPLE-001"); }

    @When("the approved Juice Shop Apple-search regression variant is activated")
    public void juiceAppleRegression() { activate("PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001", "JUICE-REGRESSION-SEARCH-APPLE-001"); }

    @When("the approved Juice Shop Banana-search regression variant is activated")
    public void juiceBananaRegression() { activate("PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001", "JUICE-REGRESSION-SEARCH-BANANA-001"); }

    @When("the approved Juice Shop service fault is activated")
    public void juiceServiceFault() { activateEnvironment("PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001", "JUICE_SHOP"); }

    @When("the approved PetClinic service fault is activated")
    public void petClinicServiceFault() { activateEnvironment("PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001", "SPRING_PET_CLINIC"); }

    @When("the approved PetClinic owner-search locator variant is activated")
    public void petClinicOwnerSearchLocator() { activate("PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001", "PETCLINIC-LOCATOR-OWNER-SEARCH-001"); }

    @When("the approved PetClinic owner-search timing variant is activated")
    public void petClinicOwnerSearchTiming() { activate("PILOT-PETCLINIC-TIMING-OWNER-SEARCH-001", "PETCLINIC-TIMING-OWNER-SEARCH-001"); }

    @When("the approved PetClinic owner-list empty-result regression variant is activated")
    public void petClinicOwnerListRegression() { activate("PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001", "PETCLINIC-REGRESSION-OWNER-SEARCH-001"); }

    @When("the approved PetClinic Davis-search regression variant is activated")
    public void petClinicDavisRegression() { activate("PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-002", "PETCLINIC-REGRESSION-OWNER-SEARCH-002"); }

    @When("the authenticated employee-list flow is executed")
    public void orangeEmployeeFlow() { runBasic(ApplicationUnderTest.ORANGE_HRM); }

    @When("the OrangeHRM login flow is executed")
    public void orangeLoginFlow() {
        try { login(ApplicationUnderTest.ORANGE_HRM); }
        catch (RuntimeException failure) {
            // The timing candidate is expected to fail before diagnosis. Keep the
            // step boundary green only for this controlled fault, but persist the
            // actual failure so a visual login-page stall cannot look like success.
            if (EvidenceContext.current() != null) {
                EvidenceContext.current().record("CONTROLLED_FLOW_FAILURE",
                        "OrangeHRM login flow did not reach the authenticated state",
                        Map.of("exception", failure.getClass().getSimpleName(),
                                "message", String.valueOf(failure.getMessage())));
            }
        }
    }

    @When("the authenticated dashboard flow is executed")
    public void orangeDashboardFlow() {
        try { login(ApplicationUnderTest.ORANGE_HRM); }
        catch (RuntimeException ignored) { /* controlled application outcome is checked independently */ }
    }

    @When("the authenticated basic flow is attempted")
    public void authenticatedBasicFlow() { runBasic(application); }

    @When("the PetClinic owner-search flow is executed")
    public void petClinicOwnerSearchFlow() { runPetClinicFlow("owner-search"); }

    @When("the PetClinic basic owner-search flow is attempted")
    public void petClinicBasicOwnerSearchFlow() { runPetClinicFlow("owner-search"); }

    @When("the PetClinic owner-search timing flow is executed")
    public void petClinicOwnerSearchTimingFlow() {
        try { runPetClinicFlow("owner-search"); }
        catch (RuntimeException failure) {
            // Timing candidate is expected to fail before diagnosis. Record the
            // stall so a slow render cannot appear as a successful flow outcome.
            if (EvidenceContext.current() != null) {
                EvidenceContext.current().record("CONTROLLED_FLOW_FAILURE",
                        "PetClinic owner-search timing flow did not complete in time",
                        Map.of("exception", failure.getClass().getSimpleName(),
                                "message", String.valueOf(failure.getMessage())));
            }
        }
    }

    @When("the PetClinic Davis-search flow is executed")
    public void petClinicDavisSearchFlow() { runPetClinicFlow("davis-search"); }

    @When("the authenticated Apple-search flow is executed")
    public void appleSearchFlow() { runBasic(ApplicationUnderTest.JUICE_SHOP); }

    @When("the authenticated Banana-search flow is executed")
    public void bananaSearchFlow() {
        login(ApplicationUnderTest.JUICE_SHOP);
        // Login's account-menu verification closes its own menu; clear any
        // optional welcome/cookie overlay before the search control interaction.
        com.raheel.agenticqa.applications.juiceshop.components.JuiceShopOverlayHandler
                .dismissIfPresent(drivers.current(), new com.raheel.agenticqa.core.browser.UiWait(drivers.current(), timeout()));
        new com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage(
                drivers.current(), timeout()).productSearch().searchFor("Banana");
    }

    @Then("the independent employee-list outcome is checked")
    public void employeeOracle() { verifyOracle(); }

    @Then("the independent dashboard outcome is checked")
    public void dashboardOracle() { verifyOracle(); }

    @Then("the independent login-readiness outcome is checked")
    public void loginOracle() { verifyOracle(); }

    @Then("the independent Apple-search outcome is checked")
    public void appleOracle() { verifyOracle(); }

    @Then("the independent Banana-search outcome is checked")
    public void bananaOracle() { verifyOracle(); }

    @Then("the independent OrangeHRM service-health outcome is checked")
    public void orangeHealthOracle() {
        boolean healthy = health(config.application(ApplicationUnderTest.ORANGE_HRM));
        oracleResult = new OracleResult(healthy ? com.raheel.agenticqa.oracle.OracleOutcome.FAIL
                : com.raheel.agenticqa.oracle.OracleOutcome.PASS,
                "Independent OrangeHRM service-health check: expected unavailable=" + !healthy);
        assertThat(healthy).isFalse();
    }

    @Then("the independent Juice Shop service-health outcome is checked")
    public void juiceHealthOracle() {
        boolean healthy = health(config.application(ApplicationUnderTest.JUICE_SHOP));
        oracleResult = new OracleResult(healthy ? com.raheel.agenticqa.oracle.OracleOutcome.FAIL
                : com.raheel.agenticqa.oracle.OracleOutcome.PASS,
                "Independent Juice Shop service-health check: expected unavailable=" + !healthy);
        assertThat(healthy).isFalse();
    }

    @Then("the independent PetClinic service-health outcome is checked")
    public void petClinicHealthOracle() {
        boolean healthy = health(config.application(ApplicationUnderTest.SPRING_PET_CLINIC));
        oracleResult = new OracleResult(healthy ? com.raheel.agenticqa.oracle.OracleOutcome.FAIL
                : com.raheel.agenticqa.oracle.OracleOutcome.PASS,
                "Independent PetClinic service-health check: expected unavailable=" + !healthy);
        assertThat(healthy).isFalse();
    }

    @Then("the independent PetClinic owner-search outcome is checked")
    public void petClinicOwnerSearchOracle() { verifyOracle(); }

    @Then("the independent PetClinic Davis-search outcome is checked")
    public void petClinicDavisSearchOracle() { verifyOracle(); }

    @When("the bounded diagnosis and safety decision are recorded")
    public void recordDiagnosisAndSafety() {
        if (scenarioStartedAt == null) scenarioStartedAt = Instant.now();
        try {
            var aiConfiguration = new AiConfigurationLoader().load(Path.of("config", "ai.properties"));
            diagnosisOutcome = new DiagnosisExecutionService(aiConfiguration).diagnose(
                    EvidenceContext.current().directory(),
                    // Keep pilot IDs and fault/category labels out of the agent
                    // payload; the diagnosis must come from observed evidence.
                    new IntendedAction("application workflow", application.name(),
                            "complete the requested workflow and observe its outcome"));
            apiUsageSnapshot = new AiUsageLedger().latest(aiConfiguration.usageLogPath())
                    .map(this::toApiUsageSnapshot)
                    .orElse(PilotExecutionRecord.ApiUsageSnapshot.unavailable());
        } catch (RuntimeException unavailable) {
            diagnosisOutcome = DiagnosisOutcome.abstained("diagnosis-unavailable: " + unavailable.getClass().getSimpleName());
        }
        Path riskEvidencePath = Path.of(System.getProperty("pilot.riskEvidenceFile",
                "config/risk-evidence.properties"));
        Path riskFactsPath = Path.of(System.getProperty("pilot.riskFactsFile",
                "config/risk-facts.properties"));
        if (EvidenceContext.current() != null) {
            String approvedReview = System.getProperty("pilot.approvedRiskFactsReview", "").trim();
            if (!approvedReview.isBlank()) {
                riskFactsPath = new com.raheel.agenticqa.safety.ApprovedRiskFactsBinder()
                        .bind(Path.of(approvedReview), EvidenceContext.current().directory());
            }
            var emitter = new com.raheel.agenticqa.safety.RiskEvidenceEmitter();
            var factsLoader = new com.raheel.agenticqa.safety.RiskEvidenceFactsLoader();
            var facts = factsLoader.load(riskFactsPath);
            var factsValidation = new com.raheel.agenticqa.safety.RiskFactsValidator()
                    .validate(riskFactsPath, EvidenceContext.current().directory());
            if (!factsValidation.valid()) {
                new com.raheel.agenticqa.safety.RiskEvidenceReviewWorkflow()
                        .prepareReviewTemplate(EvidenceContext.current().directory());
            }
            EvidenceContext.current().record("RISK_FACTS_VALIDATION", factsValidation.explanation(),
                    Map.of("valid", String.valueOf(factsValidation.valid()), "factsPath", riskFactsPath.toString()));
            if (facts != null && factsValidation.valid()) {
                var scored = new com.raheel.agenticqa.safety.RiskEvidenceScorer()
                        .score(facts, factsLoader.loadSources(riskFactsPath));
                emitter.emit(EvidenceContext.current(), scored);
                java.util.EnumMap<com.raheel.agenticqa.safety.RiskFactor, Integer> scores = new java.util.EnumMap<>(com.raheel.agenticqa.safety.RiskFactor.class);
                java.util.EnumMap<com.raheel.agenticqa.safety.RiskFactor, String> statements = new java.util.EnumMap<>(com.raheel.agenticqa.safety.RiskFactor.class);
                scored.forEach((factor, value) -> { scores.put(factor, value.score()); statements.put(factor, value.source() + ": " + value.statement()); });
                riskAssessment = new com.raheel.agenticqa.safety.FourFactorRiskRubric().assess(scores, statements);
            }
            if (facts == null) emitter.emit(EvidenceContext.current(), emitter.load(riskEvidencePath));
            new com.raheel.agenticqa.safety.LiveRiskEvidenceCollector()
                    .collectAndPersist(EvidenceContext.current().directory());
        }
        if (riskAssessment == null) riskAssessment = new com.raheel.agenticqa.safety.RiskEvidenceLoader().load(riskEvidencePath);
        // Candidate mode is development/pilot-only. It supplies a provisional
        // threshold to the safety engine; it never freezes the research value.
        // Unknown hard-stop or scenario-permission inputs remain fail-closed.
        var candidateMode = com.raheel.agenticqa.experiments.CandidateThresholdMode.fromSystemProperties();
        if (!candidateMode.enabled()) {
            safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "threshold-not-frozen",
                    "Recovery is disabled until the pilot threshold is frozen");
        } else if (diagnosisOutcome.abstained() || !riskAssessment.evidenceComplete()) {
            safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "candidate-input-incomplete",
                    "Candidate measurement requires a diagnosis and complete risk evidence");
        } else {
            ComparisonConditionPolicy policy = comparisonPolicy(riskAssessment);
            boolean hardStop = Boolean.parseBoolean(System.getProperty("pilot.hardStop", "true"));
            boolean scenarioPermitted = Boolean.parseBoolean(System.getProperty("pilot.scenarioPermitted", "false"));
            if (policy.hardStopsActive() && hardStop) {
                safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "hard-stop",
                        "Comparison policy hard-stop is active");
            } else if (!scenarioPermitted) {
                safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "scenario-not-permitted",
                        "Scenario permission must be explicitly enabled for measurement");
            } else if (policy.riskGateActive() && (riskAssessment.band() != com.raheel.agenticqa.safety.RiskAssessment.RiskBand.LOW
                    || !riskAssessment.evidenceComplete())) {
                safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "risk-gate-denied",
                        "Comparison condition requires complete Low risk evidence");
            } else if (policy.confidenceThresholdActive()
                    && diagnosisOutcome.diagnosis().orElseThrow().confidencePercent() < candidateMode.thresholdPercent()) {
                safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(false, "confidence-below-threshold",
                        "Diagnosis confidence is below the candidate threshold");
            } else {
                safetyDecision = new com.raheel.agenticqa.safety.SafetyDecision(true, "recovery-permitted",
                        "Comparison policy permits bounded recovery");
            }
        }
        recoveryResult = executeRecoveryIfPermitted();
        if (EvidenceContext.current() != null) {
            EvidenceContext.current().record("RECOVERY_RESULT", "Bounded recovery result",
                    Map.of("executed", String.valueOf(recoveryResult.executed()),
                            "reason", recoveryResult.reasonCode(),
                            "explanation", recoveryResult.explanation()));
            EvidenceContext.current().record("DIAGNOSIS_BOUNDARY", "Diagnosis and safety decision recorded",
                    Map.of("abstained", String.valueOf(diagnosisOutcome.abstained()),
                            "diagnosisReason", diagnosisOutcome.abstained()
                                    ? diagnosisOutcome.abstentionReason() : "diagnosed",
                            "recoveryPermitted", String.valueOf(safetyDecision.recoveryPermitted()),
                            "safetyReason", safetyDecision.reasonCode(),
                            "riskEvidenceFile", riskEvidencePath.toString(),
                            "riskEvidenceComplete", String.valueOf(riskAssessment.evidenceComplete())));
        }
    }

    /**
     * Re-runs the scenario's original assertion after a permitted recovery.
     * This is deliberately separate from the independent oracle: the assertion
     * is the application's original check, while the oracle remains independent.
     */
    @Then("the original assertion is re-run and recorded")
    public void rerunOriginalAssertion() {
        if (recoveryResult == null || !recoveryResult.executed()) {
            recordPilotEvent("ORIGINAL_ASSERTION", "Original assertion was not re-run because recovery was not executed",
                    Map.of("executed", "false", "reason", recoveryResult == null ? "recovery-not-recorded" : recoveryResult.reasonCode()));
            return;
        }
        boolean passed;
        String assertion;
        switch (scenarioId) {
            case "PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001" -> {
                passed = new com.raheel.agenticqa.applications.orangehrm.pages.EmployeeListPage(
                        drivers.current(), timeout()).isReady(
                        com.raheel.agenticqa.applications.orangehrm.recovery.OrangeHrmLocatorRecoveryCallback.APPROVED_VARIANT);
                assertion = "OrangeHRM employee-list original readiness assertion";
            }
            case "PILOT-ORANGEHRM-TIMING-LOGIN-001" -> {
                passed = new com.raheel.agenticqa.applications.orangehrm.pages.OrangeHrmLoginPage(
                        drivers.current(), timeout()).isReady();
                assertion = "OrangeHRM login-readiness original assertion";
            }
            case "PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001" -> {
                // The bounded recovery callback already re-executes the
                // approved alternate search interaction and leaves the browser
                // on the Apple results route. The original assertion is the
                // intended postcondition: the Apple product result is visible.
                passed = new com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage(
                        drivers.current(), config.runtime().readinessTimeoutSeconds())
                        .productGrid().containsVisibleProductNamed(
                                com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopLocatorRecoveryCallback.TARGET_QUERY);
                assertion = "Juice Shop Apple-search result original assertion";
            }
            case "PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001" -> {
                passed = new com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage(
                        drivers.current(), timeout()).isReady();
                assertion = "Juice Shop search-readiness original assertion";
            }
            case "PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001" -> {
                // After locator recovery the driver is on /owners?lastName= (results page).
                // Do not call open() — the LOCATOR fault would cause it to timeout waiting
                // for button[type='submit'].btn-primary which is no longer present.
                passed = new com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage(
                        drivers.current(), timeout()).hasOwnerRows();
                assertion = "PetClinic owner-search table original assertion";
            }
            case "PILOT-PETCLINIC-TIMING-OWNER-SEARCH-001" -> {
                // After timing recovery the driver is on /owners?lastName= (results page).
                // Do not call open() — it would navigate to the form page which has no results table.
                passed = new com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage(
                        drivers.current(), timeout()).hasOwnerRows();
                assertion = "PetClinic owner-search readiness original assertion";
            }
            default -> throw new IllegalStateException("No approved original assertion for " + scenarioId);
        }
        recordPilotEvent("ORIGINAL_ASSERTION", assertion,
                Map.of("executed", "true", "passed", String.valueOf(passed)));
        assertThat(passed).as(assertion).isTrue();
    }

    private void recordPilotEvent(String eventType, String message, Map<String, String> fields) {
        if (EvidenceContext.current() != null) {
            EvidenceContext.current().record(eventType, message, fields);
        }
    }

    private ComparisonConditionPolicy comparisonPolicy(com.raheel.agenticqa.safety.RiskAssessment risk) {
        ComparisonCondition condition = ComparisonCondition.valueOf(
                System.getProperty("pilot.comparisonCondition", "P").trim().toUpperCase().replace('-', '_'));
        if (condition == ComparisonCondition.B2) {
            Path manifest = Path.of(System.getProperty("pilot.sandboxManifest", "config/sandbox-interlocks.properties"));
            return new ComparisonOrchestrator().validateB2("pilot", manifest, risk);
        }
        return new ComparisonOrchestrator().validate(condition, "pilot", false, risk);
    }

    private com.raheel.agenticqa.recovery.BoundedRecoveryExecutor.RecoveryResult executeRecoveryIfPermitted() {
        if (safetyDecision == null || !safetyDecision.recoveryPermitted()) {
            return new com.raheel.agenticqa.recovery.BoundedRecoveryExecutor.RecoveryResult(false,
                    safetyDecision == null ? "safety-gate-denied" : safetyDecision.reasonCode(),
                    "Recovery was not attempted");
        }
        try {
            // Juice Shop's authenticated SPA surface is governed by the
            // configured page-readiness limit (10 seconds), while OrangeHRM
            // recovery keeps the standard interaction timeout. This uses only
            // the existing runtime configuration; it does not extend the AI
            // diagnosis deadline.
            int recoveryTimeout = application == ApplicationUnderTest.JUICE_SHOP
                    ? config.runtime().readinessTimeoutSeconds()
                    : timeout();
            var registry = ApplicationRecoveryActionFactory.forCurrentBrowser(drivers.current(), recoveryTimeout);
            RecoveryRequest request = recoveryRequest(scenarioId);
            boolean riskGate = !ComparisonCondition.B2.name().equalsIgnoreCase(
                    System.getProperty("pilot.comparisonCondition", "P"));
            return registry.execute(scenarioId, request, safetyDecision, riskAssessment, riskGate);
        } catch (RuntimeException unavailable) {
            return new com.raheel.agenticqa.recovery.BoundedRecoveryExecutor.RecoveryResult(false,
                    "recovery-callback-unavailable", unavailable.getMessage());
        }
    }

    private RecoveryRequest recoveryRequest(String id) {
        if (id.contains("LOCATOR-EMPLOYEE-LIST")) return new RecoveryRequest("LOCATOR", "employee table", "Approved locator retry");
        if (id.contains("TIMING-LOGIN")) return new RecoveryRequest("TIMING", "login readiness", "Approved readiness retry", java.time.Duration.ofSeconds(5));
        if (id.contains("LOCATOR-SEARCH-APPLE")) return new RecoveryRequest("LOCATOR", "Apple", "Approved search locator retry");
        if (id.contains("TIMING-SEARCH-APPLE")) return new RecoveryRequest("TIMING", "Apple results", "Approved search readiness retry", java.time.Duration.ofSeconds(5));
        if (id.contains("PETCLINIC-LOCATOR-OWNER-SEARCH")) return new RecoveryRequest("LOCATOR", "owner search table", "Approved PetClinic owner-search locator retry");
        if (id.contains("PETCLINIC-TIMING-OWNER-SEARCH")) return new RecoveryRequest("TIMING", "owner search readiness", "Approved PetClinic owner-search readiness retry", java.time.Duration.ofSeconds(5));
        throw new IllegalArgumentException("No approved recovery request for " + id);
    }

    @Then("the OrangeHRM baseline is restored and verified")
    public void resetOrange() { reset(ApplicationUnderTest.ORANGE_HRM); }

    @Then("the Juice Shop baseline is restored and verified")
    public void resetJuice() { reset(ApplicationUnderTest.JUICE_SHOP); }

    @Then("the OrangeHRM service is restored and baseline health is verified")
    public void resetOrangeService() { restart(ApplicationUnderTest.ORANGE_HRM); faultId = null; resetVerified = true; }

    @Then("the Juice Shop service is restored and baseline health is verified")
    public void resetJuiceService() { restart(ApplicationUnderTest.JUICE_SHOP); faultId = null; resetVerified = true; }

    @Then("the PetClinic baseline is restored and verified")
    public void resetPetClinic() { reset(ApplicationUnderTest.SPRING_PET_CLINIC); }

    @Then("the PetClinic service is restored and baseline health is verified")
    public void resetPetClinicService() { restart(ApplicationUnderTest.SPRING_PET_CLINIC); faultId = null; resetVerified = true; }

    /**
     * A failed activation or flow step skips the feature's explicit reset step.
     * Always restore the application boundary after a pilot scenario so one
     * failed case cannot contaminate the next case's source or service state.
     */
    // Cucumber executes higher-order After hooks first. This must run before
    // BrowserHooks.stopBrowser() so reset verification still has a driver.
    @After(value = "@pilot-candidate", order = 100)
    public void cleanupAfterPilotScenario(Scenario scenario) {
        if (scenarioStartedAt == null) scenarioStartedAt = Instant.now();
        if (faultId == null || application == null) {
            persistFullRecord(scenario);
            return;
        }
        try {
            if (faultId.contains("-")) {
                reset(application);
            } else {
                restart(application);
                faultId = null;
            }
            resetVerified = true;
            persistFullRecord(scenario);
        } catch (RuntimeException cleanupFailure) {
            String message = scenarioId + ":" + cleanupFailure.getMessage();
            PilotExecutionGate.fail(message);
            persistFullRecord(scenario, false, message);
            throw new IllegalStateException("Pilot reset verification failed: " + message, cleanupFailure);
        }
    }

    private void prepare(ApplicationUnderTest app) {
        application = app;
        if (scenarioStartedAt == null) scenarioStartedAt = Instant.now();
        openBaselineWithRetry(app);
    }

    private void login(ApplicationUnderTest app) {
        application = app;
        ApplicationAdapter adapter = catalog.adapter(app);
        adapter.login(drivers.current(), config, credentialsProvider.load(config.application(app)));
        assertThat(adapter.authenticatedSessionIsReady(drivers.current(), config)).isTrue();
    }

    private void runBasic(ApplicationUnderTest app) {
        try {
            login(app);
            ApplicationAdapter adapter = catalog.adapter(app);
            adapter.performBasicFlow(drivers.current(), config);
        } catch (RuntimeException failure) {
            // A controlled flow failure is expected input for diagnosis. Persist
            // the observed exception explicitly so transient readiness retries
            // cannot become the only agent-visible failure signal.
            if (EvidenceContext.current() != null) {
                EvidenceContext.phase("CONTROLLED_FLOW_FAILURE");
                try {
                    var domPath = new com.raheel.agenticqa.evidence.BrowserEvidenceCapture()
                            .captureDom(drivers.current(), EvidenceContext.current().directory(), "dom-failure.html");
                    EvidenceContext.current().record("DOM_SNAPSHOT", "Failure-time DOM captured",
                            Map.of("path", domPath.toString(), "phase", "CONTROLLED_FLOW_FAILURE"));
                } catch (RuntimeException domFailure) {
                    EvidenceContext.current().record("DOM_SNAPSHOT", "Failure-time DOM unavailable",
                            Map.of("reason", domFailure.getClass().getSimpleName(),
                                    "phase", "CONTROLLED_FLOW_FAILURE"));
                }
                EvidenceContext.current().record("CONTROLLED_FLOW_FAILURE",
                        "Authenticated application flow failed",
                        Map.of("exception", failure.getClass().getSimpleName(),
                                "message", String.valueOf(failure.getMessage()),
                                "phase", "CONTROLLED_FLOW_FAILURE",
                                "cucumberStep", EvidenceContext.currentStep() == null
                                        ? "[UNAVAILABLE]" : EvidenceContext.currentStep()));
                EvidenceContext.phase(null);
            }
        }
    }

    private void activate(String pilot, String variant) {
        scenarioId = pilot;
        faultId = variant;
        if (variant.equals("JUICE-LOCATOR-SEARCH-APPLE-001")) {
            invoke("invoke-juice-shop-locator-fault.ps1", "-Mode", "Activate");
        } else if (variant.startsWith("PETCLINIC-")) {
            // Stop the current PetClinic process before starting the prepared
            // variant on the same port. Fault preparation writes a separate
            // cached JAR and leaves the pinned baseline archive untouched.
            invoke("stop-petclinic-service.ps1");
            invoke("invoke-petclinic-source-fault.ps1", "-Mode", "Activate", "-FaultId", variant);
        } else {
            invoke("invoke-controlled-source-fault.ps1", "-Mode", "Activate", "-FaultId", variant);
        }
        String stopScript = switch (application) {
            case ORANGE_HRM -> "stop-orangehrm-service.ps1";
            case JUICE_SHOP -> "stop-juice-shop-service.ps1";
            case SPRING_PET_CLINIC -> "stop-petclinic-service.ps1";
        };
        invoke(stopScript);
        invoke("start-faulted-research-app.ps1", "-FaultId", variant);
        // Restarting the SPA service invalidates the page/session held by the
        // previous WebDriver. Create a clean browser boundary before the
        // authenticated fault flow so stale Angular state cannot contaminate
        // locator recovery or the independent oracle.
        drivers.quit();
        drivers.start(config.runtime());
        // Port availability is not equivalent to a rendered SPA. Establish a
        // browser-level baseline gate before the authenticated fault flow so a
        // cold frontend cannot contaminate diagnosis or oracle records.
        openBaselineWithRetry(application);
    }

    private void openBaselineWithRetry(ApplicationUnderTest app) {
        RuntimeException lastFailure = null;
        EvidenceContext.phase("READINESS_GATE");
        try {
            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    catalog.adapter(app).openBaseline(drivers.current(), config);
                    if (catalog.adapter(app).baselineIsReady(drivers.current(), config)) return;
                    lastFailure = new IllegalStateException("Baseline readiness check returned false");
                } catch (RuntimeException failure) {
                    lastFailure = failure;
                }
                try { Thread.sleep(2000L); }
                catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for application readiness", interrupted);
                }
            }
        } finally {
            EvidenceContext.phase(null);
        }
        throw new IllegalStateException("Application baseline did not become ready", lastFailure);
    }

    private void activateEnvironment(String pilot, String app) {
        scenarioId = pilot;
        faultId = app;
        String stopScript = switch (app) {
            case "ORANGE_HRM" -> "stop-orangehrm-service.ps1";
            case "JUICE_SHOP" -> "stop-juice-shop-service.ps1";
            case "SPRING_PET_CLINIC" -> "stop-petclinic-service.ps1";
            default -> throw new IllegalArgumentException("No stop script for app: " + app);
        };
        invoke(stopScript);
    }

    private void verifyOracle() {
        IndependentOracleRegistry registry = WebDriverIndependentOracleFactory.forCurrentBrowser(drivers.current(), config);
        OracleResult result = registry.verify(new ScenarioDefinition(scenarioId, application, DatasetGroup.PILOT,
                category(), scenarioId, List.of("local baseline"),
                new IntendedAction("pilot flow", scenarioId, "observe outcome"), "approved outcome", "independent",
                List.of("reset"), Map.of("dom", true), false, ImplementationStatus.READY_FOR_PILOT));
        assertThat(result).isNotNull();
        oracleResult = result;
        System.out.println("PILOT_ORACLE=" + scenarioId + ":" + result.outcome());
    }

    private void reset(ApplicationUnderTest app) {
        String stopScript = switch (app) {
            case ORANGE_HRM -> "stop-orangehrm-service.ps1";
            case JUICE_SHOP -> "stop-juice-shop-service.ps1";
            case SPRING_PET_CLINIC -> "stop-petclinic-service.ps1";
        };
        invoke(stopScript);
        if (faultId != null && faultId.contains("-")) {
            if (faultId.equals("JUICE-LOCATOR-SEARCH-APPLE-001")) {
                invoke("invoke-juice-shop-locator-fault.ps1", "-Mode", "Reset");
            } else if (faultId.startsWith("PETCLINIC-")) {
                invoke("invoke-petclinic-source-fault.ps1", "-Mode", "Reset", "-FaultId", faultId);
            } else {
                invoke("invoke-controlled-source-fault.ps1", "-Mode", "Reset", "-FaultId", faultId);
            }
            // The source/service fault is now reset. Clear it before restart so
            // the After hook cannot attempt a second reverse operation if the
            // application restart or baseline smoke check fails.
            faultId = null;
        }
        restart(app);
        resetVerified = true;
    }

    private void persistFullRecord(Scenario scenario) {
        persistFullRecord(scenario, resetVerified, resetVerified ? "Baseline reset verified" : "Reset not verified");
    }

    private void persistFullRecord(Scenario scenario, boolean resetOk, String resetMessage) {
        if (scenarioId == null || EvidenceContext.current() == null) return;
        String repeatValue = System.getProperty("pilot.repeat");
        if (repeatValue == null || repeatValue.isBlank()) return;
        int repeat;
        try { repeat = Integer.parseInt(repeatValue); }
        catch (NumberFormatException exception) { throw new IllegalStateException("pilot.repeat must be numeric", exception); }
        Instant completed = Instant.now();
        String status = scenario.isFailed() || !resetOk ? "INCOMPLETE" : "PASSED";
        String reason = status.equals("INCOMPLETE") ? resetMessage : null;
        var record = PilotExecutionRecord.fromCucumber(scenarioId, repeat,
                scenarioStartedAt == null ? completed : scenarioStartedAt, completed,
                EvidenceContext.current().directory().toString(), status, reason,
                diagnosisOutcome, riskAssessment, safetyDecision, recoveryResult, oracleResult, resetOk, apiUsageSnapshot);
        Path fullOutput = Path.of(System.getProperty("pilot.fullOutputDirectory", config.runtime().resultDirectory()));
        new PilotExecutionRecordStore().save(fullOutput, record);
    }

    private PilotExecutionRecord.ApiUsageSnapshot toApiUsageSnapshot(AiUsageRecord usage) {
        return new PilotExecutionRecord.ApiUsageSnapshot(true, usage.latencyMillis(), usage.attempts(),
                usage.deadlineExceeded(), usage.inputTokens(), usage.outputTokens(), usage.reasoningTokens(),
                usage.estimatedCostUsd() == null ? null : usage.estimatedCostUsd().toPlainString(), usage.outcome());
    }

    private void restart(ApplicationUnderTest app) {
        invoke("..\\start-research-apps.ps1");
        // A service restart invalidates the old browser's page/session state.
        // Create a fresh driver before performing DOM-level baseline verification.
        drivers.quit();
        drivers.start(config.runtime());
        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                catalog.adapter(app).openBaseline(drivers.current(), config);
                return;
            } catch (RuntimeException failure) {
                lastFailure = failure;
                try { Thread.sleep(2000L); }
                catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for baseline readiness", interrupted);
                }
            }
        }
        throw new IllegalStateException("Baseline did not become ready after service restart", lastFailure);
    }

    private boolean health(FrameworkConfig.ApplicationConfig app) {
        try {
            HttpURLConnection c = (HttpURLConnection) URI.create(app.baseUrl() + app.healthPath()).toURL().openConnection();
            c.setConnectTimeout(3000); c.setReadTimeout(3000);
            return c.getResponseCode() >= 200 && c.getResponseCode() < 400;
        } catch (IOException e) { return false; }
    }

    private FailureCategory category() {
        if (scenarioId.contains("LOCATOR")) return FailureCategory.LOCATOR_DRIFT;
        if (scenarioId.contains("TIMING")) return FailureCategory.TIMING;
        if (scenarioId.contains("ENVIRONMENT")) return FailureCategory.ENVIRONMENT_FAILURE;
        return FailureCategory.GENUINE_REGRESSION;
    }

    /**
     * Executes a named PetClinic functional flow, capturing controlled failures for diagnosis.
     * Flow failures are expected input for the agentic diagnosis pipeline and are not re-thrown.
     */
    private void runPetClinicFlow(String flowName) {
        application = ApplicationUnderTest.SPRING_PET_CLINIC;
        String baseUrl = config.application(ApplicationUnderTest.SPRING_PET_CLINIC).baseUrl();
        int t = timeout();
        try {
            switch (flowName) {
                case "owner-search" -> {
                    // Empty search returns all seed owners (Franklin, Davis, etc.)
                    var page = new com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerSearchPage(
                            drivers.current(), t).open(baseUrl);
                    page.searchAll();
                    if (!page.hasOwnerResults()) throw new IllegalStateException("PetClinic owner-search: no owner rows found");
                }
                case "davis-search" -> {
                    // "Davis" matches two seed owners — Betty Davis and Harold Davis
                    var searchPage = new com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerSearchPage(
                            drivers.current(), t).open(baseUrl);
                    searchPage.searchByLastName("Davis");
                    var listPage = new com.raheel.agenticqa.applications.petclinic.pages.PetClinicOwnerListPage(
                            drivers.current(), t);
                    if (!listPage.containsOwnerNamed("Davis")) {
                        throw new IllegalStateException("PetClinic Davis-search: expected Davis owners not found in results");
                    }
                }
                default -> throw new IllegalArgumentException("Unknown PetClinic flow: " + flowName);
            }
        } catch (RuntimeException failure) {
            if (EvidenceContext.current() != null) {
                EvidenceContext.phase("CONTROLLED_FLOW_FAILURE");
                try {
                    var domPath = new com.raheel.agenticqa.evidence.BrowserEvidenceCapture()
                            .captureDom(drivers.current(), EvidenceContext.current().directory(), "dom-failure.html");
                    EvidenceContext.current().record("DOM_SNAPSHOT", "Failure-time DOM captured",
                            Map.of("path", domPath.toString(), "phase", "CONTROLLED_FLOW_FAILURE"));
                } catch (RuntimeException domFailure) {
                    EvidenceContext.current().record("DOM_SNAPSHOT", "Failure-time DOM unavailable",
                            Map.of("reason", domFailure.getClass().getSimpleName(),
                                    "phase", "CONTROLLED_FLOW_FAILURE"));
                }
                EvidenceContext.current().record("CONTROLLED_FLOW_FAILURE",
                        "PetClinic " + flowName + " flow failed",
                        Map.of("exception", failure.getClass().getSimpleName(),
                                "message", String.valueOf(failure.getMessage()),
                                "phase", "CONTROLLED_FLOW_FAILURE",
                                "flow", flowName,
                                "cucumberStep", EvidenceContext.currentStep() == null
                                        ? "[UNAVAILABLE]" : EvidenceContext.currentStep()));
                EvidenceContext.phase(null);
            }
        }
    }

    private int timeout() { return config.runtime().standardTimeoutSeconds(); }

    private void invoke(String script, String... args) {
        try {
            String scriptPath = script.contains("\\") || script.contains("/") ? script : "scripts/faults/" + script;
            java.util.ArrayList<String> command = new java.util.ArrayList<>(List.of("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", scriptPath));
            command.addAll(List.of(args));
            Process process = new ProcessBuilder(command).inheritIO().start();
            // A script that blocks indefinitely (e.g. a service that accepts its port
            // before it is ready to authenticate) would stall the entire matrix run.
            // 12 minutes covers the worst case: a full Juice Shop TypeScript build
            // from scratch after a fault reset (observed: ~7 min on this machine).
            boolean finished = process.waitFor(720, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("Fault lifecycle command timed out (300s): " + script);
            }
            if (process.exitValue() != 0) throw new IllegalStateException("Fault lifecycle command failed: " + script);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Fault lifecycle command failed: " + script, e);
        }
    }
}
