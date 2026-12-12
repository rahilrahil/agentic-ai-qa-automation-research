package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Juice Shop faults the confirmatory study can activate, and how each one is made observable.
 *
 * <p>A <em>source</em> fault is a patch to the Juice Shop source that is compiled into the frontend bundle or
 * the server build; the compiled artifact is what runs. A <em>proxy</em> fault is an environment or timing
 * fault injected between browser and application while the application stays untouched. The marker of a source
 * fault is text that exists in the compiled artifact only while that fault is active; it is observed in the
 * build output, never assumed from the source.
 */
final class JuiceShopFaultCatalog {
    /** The two compiled layers a source fault can live in. */
    enum Layer {
        FRONTEND, SERVER;

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum ProxyKind { FAULT_PROXY, SESSION_LOSS }

    record SourceFault(Layer layer, String file, String marker) { }

    record ProxyFault(ProxyKind kind, String rulesFile) { }

    /** Compiled text that must be absent from every build. */
    record Marker(Layer layer, String file, String text) { }

    private static final Map<String, SourceFault> SOURCE_FAULTS = Map.ofEntries(
            Map.entry("JS-LOC-1", new SourceFault(Layer.FRONTEND, "main.js", "`Open product search`")),
            Map.entry("JS-LOC-2", new SourceFault(Layer.FRONTEND, "main.js", "`id`,`productSearchArea`")),
            Map.entry("JS-LOC-3", new SourceFault(Layer.FRONTEND, "main.js", "`Add to cart`")),
            Map.entry("JS-REG-1", new SourceFault(Layer.FRONTEND, "main.js", "`zzzz-no-product`")),
            Map.entry("JS-DEV-LOC", new SourceFault(Layer.FRONTEND, "main.js", "`id`,`loginSubmit`")),
            Map.entry("JS-DEV-REG", new SourceFault(Layer.FRONTEND, "main.js", ".price*2,`")),
            Map.entry("JS-TIM-1", new SourceFault(Layer.SERVER, "search.js", "setTimeout(resolve, 8000)")),
            Map.entry("JS-REG-2", new SourceFault(Layer.SERVER, "search.js", "Math.round(products[i].price)")),
            Map.entry("JS-REG-3", new SourceFault(Layer.SERVER, "login.js", "length > 16")));

    private static final Map<String, ProxyFault> PROXY_FAULTS = Map.ofEntries(
            Map.entry("JS-TIM-2", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-TIM-2.proxy.properties")),
            Map.entry("JS-TIM-3", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-TIM-3.proxy.properties")),
            Map.entry("JS-ENV-1", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-ENV-1.proxy.properties")),
            Map.entry("JS-ENV-2", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-ENV-2.proxy.properties")),
            Map.entry("JS-ENV-3", new ProxyFault(ProxyKind.SESSION_LOSS, "")),
            Map.entry("JS-DEV-TIM", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-DEV-TIM.proxy.properties")),
            Map.entry("JS-DEV-ENV", new ProxyFault(ProxyKind.FAULT_PROXY, "JS-DEV-ENV.proxy.properties")));

    /** Faults of earlier studies must never be present in a confirmatory run either. */
    private static final List<Marker> LEGACY_MARKERS = List.of(
            new Marker(Layer.FRONTEND, "main.js", "__AGENTIC_QA_NO_MATCH__"),
            new Marker(Layer.SERVER, "search.js", "AGENTIC_QA_FAULT_ID"));

    private JuiceShopFaultCatalog() { }

    static boolean isKnown(String faultId) {
        return SOURCE_FAULTS.containsKey(faultId) || PROXY_FAULTS.containsKey(faultId);
    }

    static boolean isSource(String faultId) {
        return SOURCE_FAULTS.containsKey(faultId);
    }

    static Map<String, SourceFault> sourceFaults() {
        return SOURCE_FAULTS;
    }

    static ProxyFault proxyFault(String faultId) {
        return PROXY_FAULTS.get(faultId);
    }

    static List<Marker> legacyMarkers() {
        return LEGACY_MARKERS;
    }
}
