package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultController;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import java.nio.file.Path;

/**
 * Chooses the fault controller of the application a fault belongs to. Fault ids carry their application prefix
 * (JS- for Juice Shop, PC- for PetClinic), the same convention the control scripts use.
 */
public final class StudyFaultController implements FaultController {
    private final JuiceShopFaultController juiceShop;
    private final ScriptFaultController scripted;

    public StudyFaultController(Path frameworkRoot) {
        this.juiceShop = new JuiceShopFaultController(frameworkRoot);
        this.scripted = new ScriptFaultController(frameworkRoot);
    }

    @Override
    public Endpoint activate(String faultId) {
        return forFault(faultId).activate(faultId);
    }

    @Override
    public Endpoint resetState(String faultId) {
        return forFault(faultId).resetState(faultId);
    }

    @Override
    public Endpoint baseline(ApplicationUnderTest application) {
        return application == ApplicationUnderTest.JUICE_SHOP ? juiceShop.baseline(application) : scripted.baseline(application);
    }

    private FaultController forFault(String faultId) {
        return faultId.startsWith("JS-") ? juiceShop : scripted;
    }
}
