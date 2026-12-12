package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.confirmatory.IndependentChannel;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import com.raheel.agenticqa.oracle.OracleOutcome;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Independent post-decision oracles. Each one decides on two observations that do not share code with the
 * flows: the application's own answer fetched over the direct HTTP channel (bypassing browser and fault
 * proxy), and the browser's end state read from its serialised DOM. Expected values are the seed constants.
 * PASS requires both; an unreachable application or unreadable browser is UNKNOWN, never FAIL or PASS.
 */
final class PetClinicOracles {
    private PetClinicOracles() { }

    /**
     * The intended behaviour of a last-name search: the application returns exactly the seeded owners with
     * that last name, and the browser ends on a page that shows exactly those owners. Only for surnames with
     * two or more matches, because a single match is redirected and is covered by {@link #ownerRecord}.
     */
    static OracleOutcome ownerSearch(ScenarioContext context, String lastName) {
        List<String> expected = PetClinicSeed.namesWithLastNamePrefix(lastName);
        if (expected.size() < 2) throw new IllegalArgumentException("single-match searches are redirected: " + lastName);
        IndependentChannel.Response served = context.channel().get(direct(context, "owners?lastName=" + lastName));
        if (served.status() == -1) return OracleOutcome.UNKNOWN;
        if (!expected.equals(sorted(PetClinicHtml.ownerRows(served.body())))) return OracleOutcome.FAIL;
        return browserShows(context, html -> expected.equals(sorted(PetClinicHtml.ownersShown(html))), null);
    }

    /** The intended behaviour of opening one owner: the application serves the seeded record and the browser shows it. */
    static OracleOutcome ownerRecord(ScenarioContext context, int ownerId) {
        PetClinicSeed.Owner seed = PetClinicSeed.owner(ownerId);
        IndependentChannel.Response served = context.channel().get(direct(context, "owners/" + ownerId));
        if (served.status() == -1) return OracleOutcome.UNKNOWN;
        if (served.status() != 200 || !recordMatches(seed, served.body())) return OracleOutcome.FAIL;
        return browserShows(context, html -> recordMatches(seed, html), "/owners/" + ownerId);
    }

    /**
     * The intended behaviour of booking a visit: the intended pet has its seeded visits plus exactly one new
     * visit with the given description, and the owner's other pet is unchanged.
     */
    static OracleOutcome visitBooked(ScenarioContext context, String description) {
        IndependentChannel.Response served = context.channel().get(direct(context, "owners/6"));
        if (served.status() == -1) return OracleOutcome.UNKNOWN;
        if (served.status() != 200) return OracleOutcome.FAIL;
        Map<String, List<String>> visits = PetClinicHtml.petVisits(served.body());
        List<String> expectedSamantha = new ArrayList<>(PetClinicSeed.SAMANTHA_VISITS);
        expectedSamantha.add(description);
        boolean correct = sorted(expectedSamantha).equals(sorted(visits.getOrDefault("Samantha", List.of())))
                && sorted(PetClinicSeed.MAX_VISITS).equals(sorted(visits.getOrDefault("Max", List.of())));
        return correct ? OracleOutcome.PASS : OracleOutcome.FAIL;
    }

    /** The intended behaviour of the veterinarians list: the application serves the seeded vets and the browser shows them. */
    static OracleOutcome vetList(ScenarioContext context) {
        IndependentChannel.Response served = context.channel().get(direct(context, "vets.html"));
        if (served.status() == -1) return OracleOutcome.UNKNOWN;
        if (!PetClinicSeed.FIRST_PAGE_VETS.equals(PetClinicHtml.vetRows(served.body()))) return OracleOutcome.FAIL;
        return browserShows(context, html -> PetClinicSeed.FIRST_PAGE_VETS.equals(PetClinicHtml.vetRows(html)), "/vets.html");
    }

    /** The intended behaviour of navigating to owner search: the browser ends on the search form. */
    static OracleOutcome ownerSearchForm(ScenarioContext context) {
        IndependentChannel.Response served = context.channel().get(direct(context, "owners/find"));
        if (served.status() == -1) return OracleOutcome.UNKNOWN;
        if (served.status() != 200) return OracleOutcome.FAIL;
        return browserShows(context, html -> html.contains("id=\"lastName\""), "/owners/find");
    }

    private static boolean recordMatches(PetClinicSeed.Owner seed, String html) {
        return PetClinicHtml.detailName(html).filter(seed.fullName()::equals).isPresent()
                && PetClinicHtml.detailTelephone(html).filter(seed.telephone()::equals).isPresent()
                && seed.petNames().equals(PetClinicHtml.petNames(html));
    }

    /** @param requiredPath the exact path the browser must be on, or null when only the content matters */
    private static OracleOutcome browserShows(ScenarioContext context, Predicate<String> content,
                                              String requiredPath) {
        try {
            awaitDocumentSettled(context);
            if (requiredPath != null && !requiredPath.equals(PetClinicHtml.pathOf(context.driver().getCurrentUrl()))) {
                return OracleOutcome.FAIL;
            }
            return content.test(context.driver().getPageSource()) ? OracleOutcome.PASS : OracleOutcome.FAIL;
        } catch (WebDriverException unreadable) {
            return OracleOutcome.UNKNOWN;
        }
    }

    /** Page source read while a navigation is still committing can be partial, so wait for the document to finish. */
    private static void awaitDocumentSettled(ScenarioContext context) {
        try {
            new WebDriverWait(context.driver(), Duration.ofSeconds(context.timeoutSeconds())).until(driver ->
                    "complete".equals(((JavascriptExecutor) driver).executeScript("return document.readyState;")));
        } catch (TimeoutException unsettled) {
            // The unsettled document is judged as it stands; the caller's content check decides.
        }
    }

    private static String direct(ScenarioContext context, String path) {
        String base = context.directBaseUrl();
        return (base.endsWith("/") ? base : base + "/") + path;
    }

    private static List<String> sorted(List<String> values) {
        return values.stream().sorted().toList();
    }
}
