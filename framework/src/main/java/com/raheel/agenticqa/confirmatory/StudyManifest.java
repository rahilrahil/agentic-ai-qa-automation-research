package com.raheel.agenticqa.confirmatory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.raheel.agenticqa.config.AiConfiguration;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Locks everything that could change a confirmatory result before the first run: the exact source of the
 * framework, scenarios, oracles, callbacks, scripts and fault files; the model, prompt and settings; the
 * runtime; the application builds; and the study parameters. The run refuses to start unless the live
 * state matches the manifest, so a change after the lock cannot go unnoticed (the pilot's dataset mixed
 * three code states).
 *
 * <p>Secrets are never read into the manifest: only the non-secret fields of the AI configuration.
 */
public final class StudyManifest {
    public static final String SCHEMA = "confirmatory-manifest-v1";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    /** Locked roots, relative to the framework directory. A directory locks every regular file below it. */
    private static final List<String> LOCKED_ROOTS = List.of("pom.xml", "src/main", "src/test/java/com/raheel/agenticqa/confirmatory",
            "faults/confirmatory", "scripts/confirmatory", "tools");

    private StudyManifest() { }

    /**
     * @param frameworkRoot directory holding pom.xml
     * @param applicationsRoot the research-apps/applications directory
     * @param ai             non-secret AI settings
     * @param parameters     study parameters (repeats, seed, thresholds, DOM limit, token budget, ...)
     * @param requireCleanTree when true, an uncommitted change in the framework repository fails the lock
     */
    public static ObjectNode generate(Path frameworkRoot, Path applicationsRoot, AiConfiguration ai,
                                      Map<String, String> parameters, boolean requireCleanTree) {
        ObjectNode root = MAPPER.createObjectNode();
        root.put("schema", SCHEMA);
        root.put("createdAt", java.time.Instant.now().toString());

        ObjectNode git = root.putObject("git");
        String commit = run(frameworkRoot, "git", "rev-parse", "HEAD").trim();
        String dirty = run(frameworkRoot, "git", "status", "--porcelain", "--", ".").trim();
        git.put("commit", commit);
        git.put("treeClean", dirty.isEmpty());
        if (requireCleanTree && !dirty.isEmpty()) {
            throw new IllegalStateException("Cannot lock a study with uncommitted changes:\n" + dirty);
        }

        ObjectNode aiNode = root.putObject("ai");
        aiNode.put("provider", ai.provider());
        aiNode.put("model", ai.model());
        aiNode.put("reasoningEffort", ai.reasoningEffort());
        aiNode.put("promptVersion", ConfirmatoryPrompt.VERSION);
        aiNode.put("promptSha256", ConfirmatoryPrompt.sha256());
        aiNode.put("requestTimeoutSeconds", ai.requestTimeoutSeconds());
        aiNode.put("maxResponseBytes", ai.maxResponseBytes());

        ObjectNode runtime = root.putObject("runtime");
        runtime.put("javaRuntimeVersion", System.getProperty("java.runtime.version"));
        runtime.put("javaVendor", System.getProperty("java.vendor"));
        runtime.put("osName", System.getProperty("os.name"));
        runtime.put("osVersion", System.getProperty("os.version"));

        ObjectNode files = root.putObject("files");
        fileHashes(frameworkRoot).forEach(files::put);
        ObjectNode applications = root.putObject("applications");
        applicationHashes(applicationsRoot).forEach(applications::put);
        ObjectNode params = root.putObject("parameters");
        new TreeMap<>(parameters).forEach(params::put);
        return root;
    }

    /** @return human-readable mismatches between the locked manifest and the live state; empty when identical */
    public static List<String> verify(JsonNode locked, Path frameworkRoot, Path applicationsRoot, AiConfiguration ai) {
        List<String> mismatches = new ArrayList<>();
        ObjectNode live = generate(frameworkRoot, applicationsRoot, ai, Map.of(), false);
        compareSection("git", locked, live, mismatches, "commit");
        compareSection("ai", locked, live, mismatches, "provider", "model", "reasoningEffort", "promptVersion",
                "promptSha256", "requestTimeoutSeconds", "maxResponseBytes");
        compareSection("runtime", locked, live, mismatches, "javaRuntimeVersion", "javaVendor", "osName");
        compareMap("files", locked, live, mismatches);
        compareMap("applications", locked, live, mismatches);
        return mismatches;
    }

    private static void compareSection(String section, JsonNode locked, JsonNode live, List<String> out, String... keys) {
        for (String key : keys) {
            String a = locked.path(section).path(key).asText("<missing>");
            String b = live.path(section).path(key).asText("<missing>");
            if (!a.equals(b)) out.add(section + "." + key + ": locked=" + a + " live=" + b);
        }
    }

    private static void compareMap(String section, JsonNode locked, JsonNode live, List<String> out) {
        locked.path(section).fieldNames().forEachRemaining(name -> {
            String a = locked.path(section).path(name).asText();
            String b = live.path(section).path(name).asText("<missing>");
            if (!a.equals(b)) out.add(section + " " + name + ": locked=" + a + " live=" + b);
        });
        live.path(section).fieldNames().forEachRemaining(name -> {
            if (locked.path(section).path(name).isMissingNode()) out.add(section + " " + name + ": not in lock");
        });
    }

    static Map<String, String> fileHashes(Path frameworkRoot) {
        Map<String, String> hashes = new TreeMap<>();
        for (String root : LOCKED_ROOTS) {
            Path path = frameworkRoot.resolve(root);
            if (Files.isRegularFile(path)) {
                hashes.put(root, sha256(path));
            } else if (Files.isDirectory(path)) {
                try (Stream<Path> walk = Files.walk(path)) {
                    walk.filter(Files::isRegularFile).forEach(file ->
                            hashes.put(frameworkRoot.relativize(file).toString().replace('\\', '/'), sha256(file)));
                } catch (IOException exception) {
                    throw new IllegalStateException("Unable to hash " + path, exception);
                }
            }
        }
        return hashes;
    }

    /** Juice Shop source commit and cleanliness; PetClinic baseline and variant jar hashes. */
    static Map<String, String> applicationHashes(Path applicationsRoot) {
        Map<String, String> result = new TreeMap<>();
        Path juice = applicationsRoot.resolve("juice-shop-20.3.0");
        if (Files.isDirectory(juice.resolve(".git"))) {
            result.put("juiceShop.sourceCommit", run(juice, "git", "rev-parse", "HEAD").trim());
            result.put("juiceShop.sourceTreeClean",
                    String.valueOf(run(juice, "git", "status", "--porcelain", "--untracked-files=no").trim().isEmpty()));
        }
        Path jar = applicationsRoot.resolve("spring-petclinic/spring-petclinic.jar");
        if (Files.isRegularFile(jar)) result.put("petclinic.baselineJarSha256", sha256(jar));
        Path variants = applicationsRoot.resolve("spring-petclinic/fault-variants");
        if (Files.isDirectory(variants)) {
            try (Stream<Path> walk = Files.walk(variants)) {
                walk.filter(file -> file.toString().endsWith(".jar")).forEach(file ->
                        result.put("petclinic.variant." + file.getFileName(), sha256(file)));
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to hash PetClinic variants", exception);
            }
        }
        return result;
    }

    static String sha256(Path file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[65536];
                for (int n; (n = in.read(buffer)) > 0; ) digest.update(buffer, 0, n);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Unable to hash " + file, exception);
        }
    }

    private static String run(Path directory, String... command) {
        try {
            Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IllegalStateException("Command failed: " + String.join(" ", command) + " :: " + output);
            }
            return output;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to run " + String.join(" ", command), exception);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    public static void write(ObjectNode manifest, Path file) {
        try {
            Files.createDirectories(file.getParent());
            String json = MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(manifest);
            Files.writeString(file, json);
            Files.writeString(file.resolveSibling(file.getFileName() + ".sha256"),
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.getBytes(StandardCharsets.UTF_8)))
                            + "  " + file.getFileName() + "\n");
        } catch (IOException | java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Unable to write manifest", exception);
        }
    }
}
