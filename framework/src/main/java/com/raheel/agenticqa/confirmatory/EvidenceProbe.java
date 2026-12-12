package com.raheel.agenticqa.confirmatory;

import com.raheel.agenticqa.evidence.EvidenceSanitizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogType;

/**
 * Generic, application-independent observations taken at the failure boundary. These feed both the
 * agent-visible evidence text and the risk derivation. They are probes of what the browser can see; they
 * never read the injected fault, the scenario category or an oracle result.
 */
public final class EvidenceProbe {
    private static final Pattern BLOCKS = Pattern.compile("(?is)<(script|style|svg|noscript)\\b.*?</\\1>");
    private static final Pattern COMMENTS = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private EvidenceProbe() { }

    /**
     * Removes script, style, svg and comment blocks and collapses whitespace, then keeps at most
     * {@code maxChars}. The limit is part of the study lock: it bounds token cost, and a cut-off is
     * recorded by the caller so evidence truncation is never silent.
     */
    public static String trimDom(String html, int maxChars) {
        String text = COMMENTS.matcher(BLOCKS.matcher(html == null ? "" : html).replaceAll("")).replaceAll("");
        text = WHITESPACE.matcher(text).replaceAll(" ").trim();
        return text.length() <= maxChars ? text : text.substring(0, maxChars);
    }

    /** Counts visible interactive elements whose text, id, name, title or aria-label contains any token. */
    public static int countPlausibleTargets(WebDriver driver, List<String> tokens) {
        String script = "var tokens = arguments[0].map(function(t){return t.toLowerCase();});"
                + "var nodes = document.querySelectorAll('button, a, input, select, textarea, [role=button], [role=link]');"
                + "var count = 0;"
                + "nodes.forEach(function(n){"
                + " var r = n.getBoundingClientRect(); var style = window.getComputedStyle(n);"
                + " if (r.width === 0 || r.height === 0 || style.visibility === 'hidden' || style.display === 'none') return;"
                + " var hay = [n.innerText, n.id, n.getAttribute('name'), n.getAttribute('title'),"
                + "   n.getAttribute('aria-label'), n.getAttribute('placeholder'), n.getAttribute('value')]"
                + "   .join(' ').toLowerCase();"
                + " if (tokens.some(function(t){return hay.indexOf(t) >= 0;})) count++;"
                + "});"
                + "return count;";
        Object value = ((JavascriptExecutor) driver).executeScript(script, tokens);
        return value instanceof Number number ? number.intValue() : 0;
    }

    /** Browser console errors plus resources that finished with an HTTP error status, as short strings. */
    public static List<String> errorSignals(WebDriver driver) {
        java.util.ArrayList<String> signals = new java.util.ArrayList<>();
        try {
            driver.manage().logs().get(LogType.BROWSER).forEach(entry -> {
                if (entry.getLevel().intValue() >= java.util.logging.Level.SEVERE.intValue()) {
                    signals.add("console: " + EvidenceSanitizer.sanitize(firstLine(entry.getMessage())));
                }
            });
        } catch (RuntimeException unavailable) {
            // Console logs are an optional source; absence is not evidence of health.
        }
        try {
            Object failed = ((JavascriptExecutor) driver).executeScript(
                    "return performance.getEntriesByType('resource').filter(function(e){return e.responseStatus >= 400;})"
                            + ".map(function(e){return e.responseStatus + ' ' + e.name;});");
            if (failed instanceof List<?> list) {
                list.forEach(item -> signals.add("request: " + EvidenceSanitizer.sanitize(String.valueOf(item))));
            }
        } catch (RuntimeException unavailable) {
            // Same rule: missing performance entries are unavailable evidence, not a clean signal.
        }
        return signals;
    }

    /** @return true when reachable with a non-error status, false when down or erroring */
    public static boolean healthUp(IndependentChannel channel, String healthUrl) {
        return channel.get(healthUrl).ok();
    }

    /** First line only, lower-cased copy not needed; strips Selenium's trailing documentation links. */
    public static String firstLine(String message) {
        if (message == null) return "";
        String line = message.strip().split("\\R", 2)[0];
        return line.length() > 300 ? line.substring(0, 300) : line;
    }

    /** Keeps hidden experiment tokens out of agent-visible text even if an exception message carries them. */
    public static String scrubHidden(String value, List<String> hiddenTokens) {
        String scrubbed = value == null ? "" : value;
        for (String token : hiddenTokens) {
            scrubbed = Pattern.compile(Pattern.quote(token), Pattern.CASE_INSENSITIVE).matcher(scrubbed)
                    .replaceAll("[HIDDEN]");
        }
        return scrubbed.toLowerCase(Locale.ROOT).contains("agentic_qa") ? "[HIDDEN]" : scrubbed;
    }
}
