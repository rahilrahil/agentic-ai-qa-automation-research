package com.raheel.agenticqa.applications.common;

import com.raheel.agenticqa.applications.juiceshop.workflows.JuiceShopAdapter;
import com.raheel.agenticqa.applications.orangehrm.workflows.OrangeHrmAdapter;
import com.raheel.agenticqa.applications.petclinic.workflows.PetClinicAdapter;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;

import java.util.EnumMap;
import java.util.Map;

/** Resolves application behavior through a stable shared contract. */
public final class ApplicationCatalog {
    private final Map<ApplicationUnderTest, ApplicationAdapter> adapters;

    public ApplicationCatalog() {
        EnumMap<ApplicationUnderTest, ApplicationAdapter> values = new EnumMap<>(ApplicationUnderTest.class);
        register(values, new OrangeHrmAdapter());
        register(values, new JuiceShopAdapter());
        register(values, new PetClinicAdapter());
        adapters = Map.copyOf(values);
    }

    public ApplicationAdapter adapter(ApplicationUnderTest application) {
        ApplicationAdapter adapter = adapters.get(application);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter registered for " + application);
        }
        return adapter;
    }

    private void register(Map<ApplicationUnderTest, ApplicationAdapter> values, ApplicationAdapter adapter) {
        if (values.put(adapter.application(), adapter) != null) {
            throw new IllegalStateException("Duplicate adapter for " + adapter.application());
        }
    }
}
