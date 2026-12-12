package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.raheel.agenticqa.confirmatory.FaultController;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.ProxyFault;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.ProxyKind;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.SourceFault;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * Fault control for Juice Shop in the confirmatory study.
 *
 * <p>It replaces the PowerShell control script for this application: the host's antivirus blocks that script
 * when the study harness starts it, and this class implements the same contract in Java instead (the script's
 * behaviour is ported, not obfuscated or bypassed). The contract is that of {@link FaultController}: after
 * {@link #activate}, {@link #resetState} or {@link #baseline} exactly the requested fault is active in the
 * <em>compiled</em> application, which is verified here and again by each scenario's own fault verification.
 *
 * <p>The fault id is a process-local control; it is never written into anything the browser can read. Only
 * processes recorded in the state directory are stopped, and the application listener on its port is adopted
 * only when it is the pinned Node.js image that serves Juice Shop. Calls are serialized because every call
 * restarts the one shared application instance.
 */
public final class JuiceShopFaultController implements FaultController {
    private static final int APP_PORT = 3000;
    private static final int PROXY_PORT = 3100;
    private static final String DIRECT_URL = "http://localhost:" + APP_PORT;
    private static final String PROXY_URL = "http://localhost:" + PROXY_PORT;
    private static final int PRODUCTS_SEEDED = 40;

    private final Path frameworkRoot;
    private final Path researchRoot;
    private final Path appRoot;
    private final Path node;
    private final Path java;
    private final Path faultDirectory;
    private final Path stateDirectory;
    private final JuiceShopSourceBuild build;
    private final ObjectMapper mapper = new ObjectMapper();

    public JuiceShopFaultController(Path frameworkRoot) {
        this.frameworkRoot = frameworkRoot.toAbsolutePath().normalize();
        this.researchRoot = this.frameworkRoot.getParent();
        this.appRoot = researchRoot.resolve("applications/juice-shop-20.3.0");
        Path nodeDirectory = researchRoot.resolve("runtime/node-v26.8.1");
        this.node = nodeDirectory.resolve("node.exe");
        this.java = researchRoot.resolve("runtime/jdk-21/bin/java.exe");
        this.faultDirectory = this.frameworkRoot.resolve("faults/confirmatory/juice");
        this.stateDirectory = researchRoot.resolve("logs/confirmatory-juice");
        this.build = new JuiceShopSourceBuild(appRoot, researchRoot, faultDirectory, stateDirectory, nodeDirectory);
    }

    @Override
    public synchronized Endpoint activate(String faultId) {
        requireKnown(faultId);
        return guarded("activate " + faultId, () -> {
            stopProxy();
            stopApp();
            build.setAllLayers(faultId);
            startApp();
            return exposeFault(faultId);
        });
    }

    @Override
    public synchronized Endpoint resetState(String faultId) {
        requireKnown(faultId);
        return guarded("reset " + faultId, () -> {
            stopProxy();
            stopApp();
            startApp();
            return exposeFault(faultId);
        });
    }

    @Override
    public synchronized Endpoint baseline(ApplicationUnderTest application) {
        if (application != ApplicationUnderTest.JUICE_SHOP) throw new IllegalArgumentException("Not a Juice Shop application: " + application);
        return guarded("baseline", () -> {
            stopProxy();
            stopApp();
            build.setAllLayers(null);
            startApp();
            assertServedBundle(null);
            return new Endpoint(DIRECT_URL, DIRECT_URL);
        });
    }

    /** Source faults are served by the application itself; every other fault is injected by a proxy in front of a clean app. */
    private Endpoint exposeFault(String faultId) throws IOException, InterruptedException {
        if (JuiceShopFaultCatalog.isSource(faultId)) {
            assertServedBundle(faultId);
            return new Endpoint(DIRECT_URL, DIRECT_URL);
        }
        assertServedBundle(null);
        startProxy(faultId);
        return new Endpoint(PROXY_URL, DIRECT_URL);
    }

    private static void requireKnown(String faultId) {
        if (!JuiceShopFaultCatalog.isKnown(faultId)) throw new IllegalArgumentException("Unknown Juice Shop fault id: " + faultId);
    }

    @FunctionalInterface
    private interface Step {
        Endpoint run() throws IOException, InterruptedException;
    }

    private Endpoint guarded(String what, Step step) {
        try {
            Files.createDirectories(stateDirectory);
            return step.run();
        } catch (IOException failure) {
            throw new IllegalStateException("Juice Shop fault control failed (" + what + ")", failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Juice Shop fault control interrupted (" + what + ")", interrupted);
        }
    }

    // ------------------------------------------------------------------ application and proxy processes

    private Path pidFile(String name) {
        return stateDirectory.resolve(name + ".pid");
    }

    private OptionalInt trackedPid(String name) throws IOException {
        Path file = pidFile(name);
        if (!Files.exists(file)) return OptionalInt.empty();
        String value = Files.readString(file, StandardCharsets.UTF_8).trim();
        return value.matches("\\d+") ? OptionalInt.of(Integer.parseInt(value)) : OptionalInt.empty();
    }

    private void stopTracked(String name, String imageName) throws IOException, InterruptedException {
        OptionalInt pid = trackedPid(name);
        if (pid.isPresent()) {
            // The pid file may outlive its process and the number can be reused; only a matching image is ours.
            if (JuiceShopProcesses.imageNameIs(pid.getAsInt(), imageName)) JuiceShopProcesses.stop(pid.getAsInt());
            Files.deleteIfExists(pidFile(name));
        }
    }

    private void saveListenerPid(int port, String name) throws IOException, InterruptedException {
        OptionalInt pid = JuiceShopProcesses.listenerPid(port);
        if (pid.isEmpty()) throw new IllegalStateException("Nothing is listening on port " + port + ".");
        Files.writeString(pidFile(name), Integer.toString(pid.getAsInt()), StandardCharsets.UTF_8);
    }

    private void waitUntilClosed(int port, int seconds) throws IOException, InterruptedException {
        for (int i = 0; i < seconds * 4 && JuiceShopProcesses.isListening(port); i++) Thread.sleep(250);
    }

    private void stopApp() throws IOException, InterruptedException {
        stopTracked("app", "node.exe");
        OptionalInt listener = JuiceShopProcesses.listenerPid(APP_PORT);
        if (listener.isPresent()) {
            // Anything else holding the port is not ours to stop, whatever it is.
            boolean pinnedNode = JuiceShopProcesses.image(listener.getAsInt()).map(image -> JuiceShopProcesses.sameImage(image, node)).orElse(false);
            if (!pinnedNode) throw new IllegalStateException("Port " + APP_PORT + " is held by a process that is not the pinned Juice Shop node; refusing to stop it.");
            JuiceShopProcesses.stop(listener.getAsInt());
        }
        waitUntilClosed(APP_PORT, 10);
        if (JuiceShopProcesses.isListening(APP_PORT)) throw new IllegalStateException("Juice Shop port " + APP_PORT + " did not close.");
    }

    private void startApp() throws IOException, InterruptedException {
        JuiceShopProcesses.startDetached(List.of(node.toString(), "build/app.js"), appRoot,
                stateDirectory.resolve("app.out.log"), stateDirectory.resolve("app.err.log"));
        waitAppReady();
        saveListenerPid(APP_PORT, "app");
    }

    private void waitAppReady() throws InterruptedException {
        for (int i = 0; i < 150; i++) {
            try {
                // The product table is filled by the seeding step that runs before the listener serves traffic.
                JsonNode data = mapper.readTree(JuiceShopProcesses.httpGet(DIRECT_URL + "/api/Products", 5000)).path("data");
                if (data.size() >= PRODUCTS_SEEDED) return;
            } catch (IOException notReadyYet) {
                // The application is still starting.
            }
            Thread.sleep(1000);
        }
        throw new IllegalStateException("Juice Shop did not serve the seeded product list within 150 seconds.");
    }

    private void stopProxy() throws IOException, InterruptedException {
        stopTracked("proxy", "java.exe");
        waitUntilClosed(PROXY_PORT, 10);
        if (JuiceShopProcesses.isListening(PROXY_PORT)) throw new IllegalStateException("Fault proxy port " + PROXY_PORT + " is held by an unknown process.");
    }

    private void startProxy(String faultId) throws IOException, InterruptedException {
        ProxyFault definition = JuiceShopFaultCatalog.proxyFault(faultId);
        // On this Windows build a JVM cannot open an NIO selector when its default temp directory is used for the
        // selector wake-up socket (AF_UNIX connect fails), and both proxies need one. A short plain path avoids it.
        List<String> command = new ArrayList<>(List.of(java.toString(), "-Djdk.net.unixdomain.tmpdir=" + researchRoot.resolve("logs")));
        if (definition.kind() == ProxyKind.SESSION_LOSS) {
            command.addAll(List.of(frameworkRoot.resolve("scripts/confirmatory/juice/SessionLossProxy.java").toString(),
                    Integer.toString(PROXY_PORT), DIRECT_URL));
        } else {
            Path rules = stateDirectory.resolve(faultId + ".rules.properties");
            writeProxyRules(faultDirectory.resolve(definition.rulesFile()), rules);
            command.addAll(List.of(frameworkRoot.resolve("tools/FaultProxy.java").toString(), Integer.toString(PROXY_PORT), DIRECT_URL, rules.toString()));
        }
        JuiceShopProcesses.startDetached(command, frameworkRoot, stateDirectory.resolve("proxy.out.log"), stateDirectory.resolve("proxy.err.log"));
        for (int i = 0; i < 60 && !JuiceShopProcesses.isListening(PROXY_PORT); i++) Thread.sleep(500);
        if (!JuiceShopProcesses.isListening(PROXY_PORT)) {
            throw new IllegalStateException("Fault proxy did not listen on port " + PROXY_PORT + " (see proxy.err.log).");
        }
        saveListenerPid(PROXY_PORT, "proxy");
    }

    /**
     * The truncated search page of the partial-render fault is taken from the running seeded app so it cannot
     * go stale; every other rules file is copied verbatim.
     */
    private void writeProxyRules(Path template, Path destination) throws IOException {
        String text = Files.readString(template, StandardCharsets.UTF_8);
        if (text.contains("@@PARTIAL_SEARCH_BODY@@")) {
            JsonNode search = mapper.readTree(JuiceShopProcesses.httpGet(DIRECT_URL + "/rest/products/search?q=", 20000));
            ObjectNode partial = mapper.createObjectNode().put("status", "success");
            ArrayNode items = partial.putArray("data");
            for (JsonNode item : search.path("data")) {
                if (items.size() == 4) break;
                items.add(item);
            }
            text = text.replace("@@PARTIAL_SEARCH_BODY@@", escapeForProperties(mapper.writeValueAsString(partial)));
        }
        Files.writeString(destination, text, StandardCharsets.UTF_8);
    }

    /** Properties files are read as ISO-8859-1: escape backslashes and every character outside printable ASCII. */
    static String escapeForProperties(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c == '\\') escaped.append("\\\\");
            else if (c < ' ' || c > '~') escaped.append(String.format("\\u%04x", (int) c));
            else escaped.append(c);
        }
        return escaped.toString();
    }

    /** The browser executes what the app serves, so the served bundle is checked too, not only the files on disk. */
    private void assertServedBundle(String activeFault) throws IOException {
        String served = JuiceShopProcesses.httpGet(DIRECT_URL + "/main.js", 30000);
        for (var entry : JuiceShopFaultCatalog.sourceFaults().entrySet()) {
            SourceFault fault = entry.getValue();
            if (fault.layer() != JuiceShopFaultCatalog.Layer.FRONTEND) continue;
            if (served.contains(fault.marker()) != entry.getKey().equals(activeFault)) {
                throw new IllegalStateException("Served frontend bundle does not match the requested state (marker of " + entry.getKey() + ").");
            }
        }
    }
}
