package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import com.raheel.agenticqa.confirmatory.BaselineVerification;
import com.raheel.agenticqa.confirmatory.FaultVerification;
import com.raheel.agenticqa.confirmatory.IndependentChannel;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Marker checks that prove, through the running application, which state it is in. Nothing here trusts the
 * fault-control script: a source fault is read from the markup the application really serves, a network-path
 * fault from the response the browser path really produces while the application itself is healthy.
 */
final class PetClinicChecks {
    /** A request through the fault proxy that has not been answered by then is counted as slow. */
    private static final Duration PROBE_DEADLINE = Duration.ofSeconds(3);
    static final String BASELINE_FIND_BUTTON = "<button type=\"submit\" class=\"btn btn-primary\"";
    private static final String ARM_PATH = "__fault/arm";

    private PetClinicChecks() { }

    /** The unmodified, freshly seeded application: baseline markup, and every seeded record equal to the constants. */
    static BaselineVerification baseline(ScenarioContext context) {
        IndependentChannel channel = context.channel();
        String base = context.directBaseUrl();
        IndependentChannel.Response home = channel.get(url(base, ""));
        if (!home.ok()) return new BaselineVerification(false, false, "application not reachable, status " + home.status());
        List<String> problems = new ArrayList<>();
        if (!channel.get(url(base, "owners/find")).body().contains(BASELINE_FIND_BUTTON)) problems.add("find-owners markup");
        if (!home.body().contains("Find Owners")) problems.add("navigation text");
        List<String> listed = new ArrayList<>();
        listed.addAll(PetClinicHtml.ownerRows(channel.get(url(base, "owners?page=1&lastName=")).body()));
        listed.addAll(PetClinicHtml.ownerRows(channel.get(url(base, "owners?page=2&lastName=")).body()));
        if (!PetClinicSeed.allOwnerNames().equals(listed.stream().sorted().toList())) problems.add("owner list " + listed);
        for (PetClinicSeed.Owner owner : PetClinicSeed.OWNERS) {
            String detail = channel.get(url(base, "owners/" + owner.id())).body();
            if (!PetClinicHtml.detailName(detail).filter(owner.fullName()::equals).isPresent()
                    || !PetClinicHtml.detailTelephone(detail).filter(owner.telephone()::equals).isPresent()
                    || !owner.petNames().equals(PetClinicHtml.petNames(detail))) problems.add("record of owner " + owner.id());
        }
        var visits = PetClinicHtml.petVisits(channel.get(url(base, "owners/6")).body());
        if (!PetClinicSeed.MAX_VISITS.equals(visits.get("Max")) || !PetClinicSeed.SAMANTHA_VISITS.equals(visits.get("Samantha"))) {
            problems.add("seeded visits of owner 6");
        }
        if (!PetClinicSeed.FIRST_PAGE_VETS.equals(PetClinicHtml.vetRows(channel.get(url(base, "vets.html")).body()))) {
            problems.add("veterinarians list");
        }
        return new BaselineVerification(true, problems.isEmpty(), problems.isEmpty() ? "seed data and markup intact" : String.join("; ", problems));
    }

    /**
     * A source fault: the page the application serves carries the fault marker, and the markup that exists only
     * in the clean baseline is gone.
     */
    static FaultVerification sourceFault(ScenarioContext context, String path, Predicate<String> faultMarker,
                                         Predicate<String> baselineMarker, String description) {
        IndependentChannel.Response page = context.channel().get(url(context.directBaseUrl(), path));
        if (!page.ok()) return new FaultVerification(false, false, "page " + path + " answered " + page.status());
        return new FaultVerification(faultMarker.test(page.body()), !baselineMarker.test(page.body()), description);
    }

    /**
     * A network-path fault: the browser path shows the fault signature on {@code browserPath} while the
     * application itself still serves the clean baseline, so the fault is the path and nothing else.
     * The baseline-only marker is the correct content of that path, which must not arrive through the proxy.
     */
    static FaultVerification pathFault(ScenarioContext context, String browserPath, String baselineContent,
                                       Predicate<TimedRequest.Result> signature, String description) {
        TimedRequest.Result observed = TimedRequest.get(url(context.browserBaseUrl(), browserPath), PROBE_DEADLINE);
        BaselineVerification direct = baseline(context);
        boolean baselineContentArrived = observed.answeredOk() && observed.body().contains(baselineContent);
        return new FaultVerification(signature.test(observed) && direct.verified(), !baselineContentArrived,
                description + "; direct baseline: " + direct.detail());
    }

    /** Restarts the proxy's activation clock so a time-limited fault window starts now. */
    static void armPath(ScenarioContext context) {
        TimedRequest.get(url(context.browserBaseUrl(), ARM_PATH), PROBE_DEADLINE);
    }

    private static String url(String base, String path) {
        return (base.endsWith("/") ? base : base + "/") + path;
    }
}
