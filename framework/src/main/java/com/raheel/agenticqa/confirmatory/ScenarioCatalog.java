package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopScenarios;
import com.raheel.agenticqa.confirmatory.scenarios.petclinic.PetClinicScenarios;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The complete, de-duplicated scenario set; ids must be unique and each id belongs to exactly one split. */
public final class ScenarioCatalog {
    private ScenarioCatalog() { }

    public static List<ConfirmatoryScenario> all() {
        List<ConfirmatoryScenario> all = new ArrayList<>(JuiceShopScenarios.all());
        all.addAll(PetClinicScenarios.all());
        Set<String> ids = new HashSet<>();
        for (ConfirmatoryScenario scenario : all) {
            if (!ids.add(scenario.id())) throw new IllegalStateException("Duplicate scenario id " + scenario.id());
        }
        return List.copyOf(all);
    }

    public static List<ConfirmatoryScenario> ofSplit(ConfirmatoryScenario.Split split) {
        return all().stream().filter(scenario -> scenario.split() == split).toList();
    }

    public static ConfirmatoryScenario byId(String id) {
        return all().stream().filter(scenario -> scenario.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown scenario " + id));
    }
}
