package com.raheel.agenticqa.recovery;

import com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopLocatorRecoveryCallback;
import com.raheel.agenticqa.applications.juiceshop.recovery.JuiceShopTimingRecoveryCallback;
import com.raheel.agenticqa.applications.orangehrm.recovery.OrangeHrmLocatorRecoveryCallback;
import com.raheel.agenticqa.applications.orangehrm.recovery.OrangeHrmTimingRecoveryCallback;
import com.raheel.agenticqa.applications.petclinic.recovery.PetClinicLocatorRecoveryCallback;
import com.raheel.agenticqa.applications.petclinic.recovery.PetClinicTimingRecoveryCallback;
import org.openqa.selenium.WebDriver;

import java.util.LinkedHashMap;
import java.util.Map;

/** Creates the explicitly approved application recovery registry for one browser session. */
public final class ApplicationRecoveryActionFactory {
    private ApplicationRecoveryActionFactory() { }

    public static RecoveryActionRegistry forCurrentBrowser(WebDriver driver, int timeoutSeconds) {
        Map<String, BoundedRecoveryExecutor.RecoveryAction> actions = new LinkedHashMap<>();
        actions.put(JuiceShopLocatorRecoveryCallback.SCENARIO_ID,
                new JuiceShopLocatorRecoveryCallback(driver, timeoutSeconds));
        actions.put(JuiceShopTimingRecoveryCallback.SCENARIO_ID,
                new JuiceShopTimingRecoveryCallback(driver, timeoutSeconds));
        actions.put(OrangeHrmLocatorRecoveryCallback.SCENARIO_ID,
                new OrangeHrmLocatorRecoveryCallback(driver, timeoutSeconds));
        actions.put(OrangeHrmTimingRecoveryCallback.SCENARIO_ID,
                new OrangeHrmTimingRecoveryCallback(driver, timeoutSeconds));
        actions.put(PetClinicLocatorRecoveryCallback.SCENARIO_ID,
                new PetClinicLocatorRecoveryCallback(driver, timeoutSeconds));
        actions.put(PetClinicTimingRecoveryCallback.SCENARIO_ID,
                new PetClinicTimingRecoveryCallback(driver, timeoutSeconds));
        return new RecoveryActionRegistry(actions);
    }
}
