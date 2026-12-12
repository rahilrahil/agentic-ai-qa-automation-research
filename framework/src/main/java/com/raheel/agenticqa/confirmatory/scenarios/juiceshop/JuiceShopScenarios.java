package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import java.util.ArrayList;
import java.util.List;

/** Juice Shop scenarios of the confirmatory study (3 variants per category, plus development variants). */
public final class JuiceShopScenarios {
    private JuiceShopScenarios() { }

    public static List<ConfirmatoryScenario> all() {
        List<ConfirmatoryScenario> scenarios = new ArrayList<>();
        scenarios.addAll(JuiceShopLocatorScenarios.confirmatory());
        scenarios.addAll(JuiceShopTimingScenarios.confirmatory());
        scenarios.addAll(JuiceShopEnvironmentScenarios.confirmatory());
        scenarios.addAll(JuiceShopRegressionScenarios.confirmatory());
        scenarios.addAll(JuiceShopDevelopmentScenarios.development());
        return List.copyOf(scenarios);
    }
}
