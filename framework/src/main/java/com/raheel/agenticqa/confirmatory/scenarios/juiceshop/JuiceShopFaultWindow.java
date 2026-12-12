package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.confirmatory.ScenarioContext;

/**
 * Starts the time window of a proxy fault. The proxy applies time-limited faults relative to the last arm
 * request, so scenarios arm it right before the flow and again right before every recovery: the effect a
 * recovery meets then does not depend on how long the diagnosis before it took.
 */
final class JuiceShopFaultWindow {
    private JuiceShopFaultWindow() { }

    static void arm(ScenarioContext context) {
        int status = context.channel().get(JuiceShopSeed.url(context.browserBaseUrl(), "__fault/arm")).status();
        if (status != 204) throw new IllegalStateException("fault window could not be started (" + status + ")");
    }
}
