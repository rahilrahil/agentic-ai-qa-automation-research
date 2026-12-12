package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.Layer;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.Marker;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopFaultCatalog.SourceFault;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Brings the Juice Shop source and its compiled artifacts to a requested fault state and proves the result.
 *
 * <p>The compiled artifact is what runs, so activation and baseline restore both rebuild it and verify it: the
 * fault markers must match the requested state, and the clean build must match a hash manifest written only
 * right after a rebuild from verified clean source. A previous study was invalidated because a locator fault
 * survived in the compiled frontend after the source had been reset; checking the compiled output is the
 * guard against that. Only files that this study's own patches touch may be restored, so unrelated local work
 * in the application source is never destroyed.
 */
final class JuiceShopSourceBuild {
    private static final Duration BUILD_TIMEOUT = Duration.ofMinutes(10);
    private static final Duration GIT_TIMEOUT = Duration.ofMinutes(2);
    private static final Pattern PATCH_FILE = Pattern.compile("^diff --git a/(.+) b/.*$");
    private static final Pattern PORCELAIN_PATH = Pattern.compile("^\\s*\\S+\\s+(.+)$");
    private static final List<String> APPLY_FLAGS = List.of("apply", "--ignore-whitespace", "--recount", "--unidiff-zero");

    private final Path appRoot;
    private final Path researchRoot;
    private final Path faultDirectory;
    private final Path stateDirectory;
    private final Path npm;
    private final Path nodeDirectory;

    JuiceShopSourceBuild(Path appRoot, Path researchRoot, Path faultDirectory, Path stateDirectory, Path nodeDirectory) {
        this.appRoot = appRoot;
        this.researchRoot = researchRoot;
        this.faultDirectory = faultDirectory;
        this.stateDirectory = stateDirectory;
        this.nodeDirectory = nodeDirectory;
        this.npm = nodeDirectory.resolve("npm.cmd");
    }

    /** Both layers, with {@code activeFault} applied to its own layer and the other layer clean. */
    void setAllLayers(String activeFault) throws IOException, InterruptedException {
        for (Layer layer : Layer.values()) {
            SourceFault fault = activeFault == null ? null : JuiceShopFaultCatalog.sourceFaults().get(activeFault);
            setLayerState(layer, fault != null && fault.layer() == layer ? activeFault : null);
        }
    }

    /** Whether the compiled files on disk carry exactly the markers of the requested state. */
    boolean markersMatch(Layer layer, String activeFault) throws IOException {
        for (Map.Entry<String, SourceFault> entry : JuiceShopFaultCatalog.sourceFaults().entrySet()) {
            SourceFault fault = entry.getValue();
            if (fault.layer() != layer) continue;
            if (markerPresent(layer, fault.file(), fault.marker()) != entry.getKey().equals(activeFault)) return false;
        }
        for (Marker legacy : JuiceShopFaultCatalog.legacyMarkers()) {
            if (legacy.layer() == layer && markerPresent(layer, legacy.file(), legacy.text())) return false;
        }
        return true;
    }

    private void setLayerState(Layer layer, String activeFault) throws IOException, InterruptedException {
        assertNoForeignSourceChanges();
        restoreSourceFiles(layer);
        if (activeFault != null) applyPatch(activeFault);
        if (layerInState(layer, activeFault)) return;
        build(layer);
        Path manifest = manifest(layer);
        if (activeFault == null && !Files.exists(manifest)) {
            // First clean build under this controller: rebuilt just now from restored source, accepted only
            // if it is marker-clean, and it becomes the reference every later baseline is compared with.
            if (!markersMatch(layer, null)) throw new IllegalStateException("Clean " + layer.key() + " build carries a fault marker.");
            Files.writeString(manifest, layerHash(layer), StandardCharsets.UTF_8);
        }
        if (!layerInState(layer, activeFault)) {
            throw new IllegalStateException(layer.key() + " build is not in the requested state after rebuild; "
                    + "the build is stale or not reproducible.");
        }
    }

    private boolean layerInState(Layer layer, String activeFault) throws IOException {
        if (!markersMatch(layer, activeFault)) return false;
        if (activeFault != null) return true;
        Path manifest = manifest(layer);
        return Files.exists(manifest) && Files.readString(manifest, StandardCharsets.UTF_8).trim().equals(layerHash(layer));
    }

    private void build(Layer layer) throws IOException, InterruptedException {
        List<String> command = List.of("cmd.exe", "/d", "/c", npm.toString(), "run", "build:" + layer.key(), "--silent", "--prefix", appRoot.toString());
        JuiceShopProcesses.Result result = JuiceShopProcesses.run(command, researchRoot, BUILD_TIMEOUT, nodeDirectory);
        Files.writeString(stateDirectory.resolve("build-" + layer.key() + ".out.log"), result.output(), StandardCharsets.UTF_8);
        if (result.exitCode() != 0) {
            throw new IllegalStateException("Juice Shop " + layer.key() + " build failed with exit code " + result.exitCode()
                    + " (build-" + layer.key() + ".out.log).");
        }
    }

    // ------------------------------------------------------------------ source control

    private void assertNoForeignSourceChanges() throws IOException, InterruptedException {
        Set<String> own = new TreeSet<>();
        for (String id : JuiceShopFaultCatalog.sourceFaults().keySet()) own.addAll(patchFiles(id));
        List<String> status = git(List.of("status", "--porcelain", "--", "frontend/src", "routes", "lib", "models", "server.ts",
                "config", "data/static")).lines();
        for (String line : status) {
            Matcher matcher = PORCELAIN_PATH.matcher(line);
            if (matcher.matches() && !own.contains(matcher.group(1).trim())) {
                throw new IllegalStateException("Unexpected local change in the Juice Shop source tree: " + line);
            }
        }
    }

    private void restoreSourceFiles(Layer layer) throws IOException, InterruptedException {
        Set<String> files = new TreeSet<>();
        JuiceShopFaultCatalog.sourceFaults().forEach((id, fault) -> {
            if (fault.layer() == layer) files.addAll(uncheckedPatchFiles(id));
        });
        for (String file : files) {
            // Restoring from the index (not reversing a patch) leaves a byte-identical baseline file even when
            // an earlier activation was interrupted halfway.
            GitResult checkout = git(List.of("checkout", "--", file));
            if (checkout.code() != 0) throw new IllegalStateException("Could not restore " + file + ": " + checkout.text());
        }
        List<String> command = new ArrayList<>(List.of("status", "--porcelain", "--"));
        command.addAll(files);
        if (!files.isEmpty() && !git(command).lines().isEmpty()) {
            throw new IllegalStateException("Source files are not clean after restore: " + files);
        }
    }

    private void applyPatch(String faultId) throws IOException, InterruptedException {
        Path patch = faultDirectory.resolve(faultId + ".patch");
        List<String> check = new ArrayList<>(APPLY_FLAGS);
        check.addAll(List.of("--check", patch.toString()));
        GitResult checked = git(check);
        if (checked.code() != 0) throw new IllegalStateException("Patch " + faultId + " cannot be applied to the clean source: " + checked.text());
        List<String> apply = new ArrayList<>(APPLY_FLAGS);
        apply.add(patch.toString());
        GitResult applied = git(apply);
        if (applied.code() != 0) throw new IllegalStateException("Patch " + faultId + " failed to apply: " + applied.text());
    }

    private List<String> patchFiles(String faultId) throws IOException {
        try (Stream<String> lines = Files.lines(faultDirectory.resolve(faultId + ".patch"), StandardCharsets.UTF_8)) {
            return lines.map(PATCH_FILE::matcher).filter(Matcher::matches).map(matcher -> matcher.group(1)).collect(Collectors.toList());
        }
    }

    private List<String> uncheckedPatchFiles(String faultId) {
        try {
            return patchFiles(faultId);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read the patch of " + faultId, failure);
        }
    }

    private record GitResult(int code, String text) {
        List<String> lines() {
            return text.lines().filter(line -> !line.isBlank()).toList();
        }
    }

    private GitResult git(List<String> arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("git", "-C", appRoot.toString()));
        command.addAll(arguments);
        JuiceShopProcesses.Result result = JuiceShopProcesses.run(command, researchRoot, GIT_TIMEOUT, null);
        return new GitResult(result.exitCode(), result.output());
    }

    // ------------------------------------------------------------------ compiled output

    private Path layerRoot(Layer layer) {
        return layer == Layer.FRONTEND ? appRoot.resolve("frontend/dist/frontend") : appRoot.resolve("build");
    }

    private Path markerDirectory(Layer layer) {
        return layer == Layer.FRONTEND ? layerRoot(layer) : appRoot.resolve("build/routes");
    }

    private boolean markerPresent(Layer layer, String file, String marker) throws IOException {
        Path path = markerDirectory(layer).resolve(file);
        return Files.exists(path) && Files.readString(path, StandardCharsets.UTF_8).contains(marker);
    }

    private Path manifest(Layer layer) {
        return stateDirectory.resolve("baseline-" + layer.key() + ".java.sha256");
    }

    /** Hash over every compiled file of the layer, so any stale or hand-edited file changes it. */
    private String layerHash(Layer layer) throws IOException {
        Path root = layerRoot(layer);
        Set<String> extensions = layer == Layer.FRONTEND ? Set.of(".js", ".html", ".css") : Set.of(".js");
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(path -> extensions.stream().anyMatch(extension -> path.getFileName().toString().endsWith(extension)))
                    .sorted().toList();
        }
        try {
            StringBuilder builder = new StringBuilder();
            for (Path file : files) {
                builder.append(root.relativize(file).toString().replace('\\', '/')).append(' ')
                        .append(HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))))
                        .append('\n');
            }
            return HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(builder.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
