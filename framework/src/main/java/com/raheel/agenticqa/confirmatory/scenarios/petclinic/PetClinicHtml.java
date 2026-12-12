package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads facts out of PetClinic HTML, either fetched directly from the application or serialised from the
 * browser. It is deliberately independent of the Page Objects the flows use, so an oracle never shares a
 * locator with the step under test. Patterns tolerate both the raw Thymeleaf output and Chrome's re-serialised DOM.
 */
final class PetClinicHtml {
    private static final Pattern OWNERS_TABLE = Pattern.compile("(?s)<table[^>]*id=\"owners\"[^>]*>(.*?)</table>");
    private static final Pattern VETS_TABLE = Pattern.compile("(?s)<table[^>]*id=\"vets\"[^>]*>(.*?)</table>");
    private static final Pattern OWNER_LINK = Pattern.compile("<a href=\"/owners/\\d+\"\\s*>([^<]+)</a>");
    private static final Pattern DETAIL_NAME = Pattern.compile("(?s)<th>Name</th>\\s*<td><b>([^<]*)</b>");
    private static final Pattern DETAIL_TELEPHONE = Pattern.compile("(?s)<th>Telephone</th>\\s*<td>([^<]*)</td>");
    private static final Pattern PET_NAME = Pattern.compile("<dd>([^<]*)</dd>");
    private static final Pattern VISIT_ROW = Pattern.compile("(?s)<tr>\\s*<td>(\\d{4}-\\d{2}-\\d{2})</td>\\s*<td>([^<]*)</td>");
    private static final Pattern VET_ROW = Pattern.compile("(?s)<tr>\\s*<td>([^<]+)</td>\\s*<td>");
    private static final String PET_BLOCK = "<dl class=\"dl-horizontal\">";

    private PetClinicHtml() { }

    /** Owner names in the owner-results table; empty when the page has no such table or no rows. */
    static List<String> ownerRows(String html) {
        return matchAllIn(OWNERS_TABLE, html, OWNER_LINK);
    }

    /** Owner names the page shows, whether it is a results list or a single owner's page. */
    static List<String> ownersShown(String html) {
        if (OWNERS_TABLE.matcher(html).find()) return ownerRows(html);
        return detailName(html).map(List::of).orElse(List.of());
    }

    /** Path of a URL without origin, query string or session suffix (for example ";jsessionid=..."). */
    static String pathOf(String url) {
        return url.replaceFirst("^[a-z]+://[^/]*", "").replaceFirst("[?#].*$", "").replaceFirst(";.*$", "");
    }

    static Optional<String> detailName(String html) {
        return first(DETAIL_NAME, html);
    }

    static Optional<String> detailTelephone(String html) {
        return first(DETAIL_TELEPHONE, html);
    }

    /** Pet names of an owner page, in display order. */
    static List<String> petNames(String html) {
        return petVisits(html).keySet().stream().toList();
    }

    /** Visit descriptions per pet name of an owner page, in display order. */
    static Map<String, List<String>> petVisits(String html) {
        Map<String, List<String>> visits = new LinkedHashMap<>();
        String[] blocks = html.split(Pattern.quote(PET_BLOCK));
        for (int i = 1; i < blocks.length; i++) {
            Matcher name = PET_NAME.matcher(blocks[i]);
            if (!name.find()) continue;
            List<String> descriptions = new ArrayList<>();
            Matcher visit = VISIT_ROW.matcher(blocks[i]);
            while (visit.find()) descriptions.add(visit.group(2).trim());
            visits.put(name.group(1).trim(), descriptions);
        }
        return visits;
    }

    static List<String> vetRows(String html) {
        return matchAllIn(VETS_TABLE, html, VET_ROW);
    }

    private static List<String> matchAllIn(Pattern container, String html, Pattern item) {
        Matcher table = container.matcher(html);
        if (!table.find()) return List.of();
        List<String> values = new ArrayList<>();
        Matcher match = item.matcher(table.group(1));
        while (match.find()) values.add(match.group(1).trim());
        return values;
    }

    private static Optional<String> first(Pattern pattern, String html) {
        Matcher match = pattern.matcher(html);
        return match.find() ? Optional.of(match.group(1).trim()) : Optional.empty();
    }
}
