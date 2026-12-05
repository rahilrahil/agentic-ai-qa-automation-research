package com.raheel.agenticqa.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Records and verifies the non-secret settings used by a frozen evaluation.
 * A held-out run must fail closed when its manifest is missing or the effective
 * settings differ from the recorded snapshot.
 */
public final class FrozenConfigurationGuard {
    private static final String ALGORITHM = "SHA-256";

    private FrozenConfigurationGuard() {
    }

    public static void freeze(Map<String, String> settings, Path manifest) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(manifest, "manifest");
        String canonical = canonical(settings);
        String content = "schema=1\nsha256=" + digest(canonical) + "\n" + canonical;
        try {
            Path parent = manifest.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(manifest, content, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write frozen configuration manifest", exception);
        }
    }

    public static void verifyHeldOut(Map<String, String> settings, Path manifest) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(manifest, "manifest");
        if (!Files.isRegularFile(manifest)) {
            throw new IllegalStateException("Frozen configuration manifest is required for held-out execution");
        }
        try {
            String stored = Files.readString(manifest, StandardCharsets.UTF_8);
            String expectedDigest = stored.lines()
                    .filter(line -> line.startsWith("sha256="))
                    .map(line -> line.substring("sha256=".length()).trim())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Frozen configuration manifest has no digest"));
            String actualDigest = digest(canonical(settings));
            if (!expectedDigest.equals(actualDigest)) {
                throw new IllegalStateException("Effective configuration differs from the frozen held-out settings");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read frozen configuration manifest", exception);
        }
    }

    static String canonical(Map<String, String> settings) {
        return new TreeMap<>(settings).entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n", "", "\n"));
    }

    private static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance(ALGORITHM)
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte current : bytes) {
                result.append(String.format("%02x", current));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(ALGORITHM + " is unavailable", exception);
        }
    }
}
