package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import java.util.ArrayList;
import java.util.List;

/** Spring PetClinic scenarios of the confirmatory study (3 variants per category, plus development variants). */
public final class PetClinicScenarios {
    private PetClinicScenarios() { }

    public static List<ConfirmatoryScenario> all() {
        List<ConfirmatoryScenario> scenarios = new ArrayList<>();
        scenarios.addAll(PetClinicLocatorScenarios.confirmatory());
        scenarios.addAll(PetClinicTimingScenarios.confirmatory());
        scenarios.addAll(PetClinicEnvironmentScenarios.confirmatory());
        scenarios.addAll(PetClinicRegressionScenarios.confirmatory());
        scenarios.addAll(PetClinicDevelopmentScenarios.development());
        return List.copyOf(scenarios);
    }
}
