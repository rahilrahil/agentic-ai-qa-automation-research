package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything measured in one scenario run, written as {@code run.json}. One AI diagnosis and the oracle
 * measurements before and after the proposed action are stored; all conditions and confidence
 * thresholds are computed offline from this record (see {@link ReplayPolicy}), so no arm can differ from
 * another because of an extra stochastic call.
 *
 * <p>Plain public fields keep the file stable for the artifact package and trivially readable by the
 * analysis scripts. A non-null {@link #errorCause} makes the run an EXECUTION_ERROR in every analysis.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class RunMeasurement {
    public String schemaVersion = "confirmatory-run-v1";
    public String studyPhase;
    public String scenarioId;
    public String application;
    public String category;
    public boolean correctRecoveryExists;
    public int repeat;
    public long seed;
    public String startedAt;
    public String completedAt;

    /** Non-null when the run is not a valid measurement. */
    public String errorCause;
    public boolean errorFatal;

    public boolean faultVerified;
    public String faultDetail;
    public boolean flowFailed;
    public String failureKind;
    public String failedStep;
    public String failureMessage;

    public String oracleWithoutAction;
    public List<String> menuOrder = new ArrayList<>();
    public StoredDiagnosis diagnosis;
    public String diagnosisInvalidReason;
    public long diagnosisLatencyMillis;

    public int plausibleTargetCount;
    public Boolean healthEndpointUp;
    public int errorSignalCount;
    public int riskTotal;
    public String riskBand;
    public Map<String, Integer> riskScores = new LinkedHashMap<>();

    public String proposedActionId;
    public String proposedActionClass;
    public boolean actionExecuted;
    public String actionError;
    public Boolean originalAssertionAfterAction;
    public String oracleAfterAction;

    /** B1 rules-only measurement, taken in a separate flow replay without any AI call. */
    public String rulesActionId;
    public boolean rulesActionExecuted;
    public String rulesActionError;
    public Boolean rulesOriginalAssertion;
    public String rulesOracleAfterAction;

    public String evidenceDirectory;
    public String browserVersion;
    public String driverVersion;

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public void write(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(this));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write " + file, exception);
        }
    }

    public static RunMeasurement read(Path file) {
        try {
            return MAPPER.readValue(Files.readString(file), RunMeasurement.class);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read " + file, exception);
        }
    }

    public boolean proposesAction() {
        return diagnosis != null && diagnosis.proposesAction();
    }
}
