package com.raheel.agenticqa.evidence;

import java.util.regex.Pattern;

/** Removes secrets and experiment ground truth before evidence crosses into the agent boundary. */
public final class EvidenceSanitizer {
    private static final Pattern SECRET = Pattern.compile(
            "(?i)(api[_-]?key|authorization|password|token|cookie|card(?:Number|_number)?)\\s*[:=]\\s*[^\\s,;]+",
            Pattern.MULTILINE);
    private static final Pattern HIDDEN_EXPERIMENT_DATA = Pattern.compile(
            "(?i)(fault[_-]?metadata|ground[_-]?truth|oracle[_-]?result)\\s*[:=]\\s*[^\\s,;]+",
            Pattern.MULTILINE);
    private static final Pattern CARD_NUMBER = Pattern.compile("\\b\\d{16}\\b");

    private EvidenceSanitizer() {
    }

    public static String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String withoutSecrets = SECRET.matcher(value).replaceAll("$1=[REDACTED]");
        String withoutCardNumbers = CARD_NUMBER.matcher(withoutSecrets).replaceAll("[CARD_REDACTED]");
        return HIDDEN_EXPERIMENT_DATA.matcher(withoutCardNumbers).replaceAll("$1=[HIDDEN]");
    }
}
