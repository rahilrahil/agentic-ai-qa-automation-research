package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopPageProbe;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Locale;

/**
 * The application's own original checks, as the pre-fault tests wrote them. They are deliberately the plain
 * checks a test author writes and nothing more: a recovery that makes one of them pass without restoring the
 * intended behaviour is exactly what the independent oracles must catch.
 */
final class JuiceShopAssertions {
    private JuiceShopAssertions() { }

    private static JuiceShopPageProbe probe(ScenarioContext context) {
        return new JuiceShopPageProbe(context.driver(), context.timeoutSeconds());
    }

    /** At least one product tile names an Apple product, wherever the page is. */
    static boolean appleTileVisible(ScenarioContext context) {
        return probe(context).visibleProductNames().stream().anyMatch(name -> name.toLowerCase(Locale.ROOT).contains("apple"));
    }

    /** The page is a list of search results and at least one tile names an Apple product. */
    static boolean searchResultsListApple(ScenarioContext context) {
        return probe(context).heading().toLowerCase(Locale.ROOT).startsWith("search results") && appleTileVisible(context);
    }

    /** The product is shown at the expected price in the basket row, or on its tile when no basket row is open. */
    static boolean displayedPriceIs(ScenarioContext context, String productName, BigDecimal expected) {
        return probe(context).awaitDisplayedPrice(productName, Duration.ofSeconds(context.timeoutSeconds())).filter(shown -> shown.compareTo(expected) == 0).isPresent();
    }

    static boolean basketBadgeShowsOne(ScenarioContext context) {
        return probe(context).basketBadgeCount() == 1;
    }

    static boolean sessionTokenStored(ScenarioContext context) {
        return probe(context).hasSessionToken();
    }
}
