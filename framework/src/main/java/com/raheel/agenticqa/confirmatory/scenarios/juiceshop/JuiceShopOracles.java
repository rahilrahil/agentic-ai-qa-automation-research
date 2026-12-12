package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopPageProbe;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import com.raheel.agenticqa.confirmatory.scenarios.juiceshop.JuiceShopSeed.Product;
import com.raheel.agenticqa.oracle.OracleOutcome;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Independent oracles. Expected values come from the seeded catalogue and accounts through the direct channel
 * (see {@link JuiceShopSeed}); the observed side is either the application's stored state, read directly, or the
 * page read with a read-only probe. An oracle never waits: it reports the state at the moment it is called, so
 * it measures what the recovery achieved and not what time would have achieved later. UNKNOWN means the
 * expected values could not be established, never that the state looked wrong.
 */
final class JuiceShopOracles {
    private JuiceShopOracles() { }

    private static JuiceShopPageProbe probe(ScenarioContext context) {
        return new JuiceShopPageProbe(context.driver(), context.timeoutSeconds());
    }

    /** PASS only when the page is the result list of {@code query} and lists exactly the products a correct search finds. */
    static OracleOutcome searchResults(ScenarioContext context, String query) {
        List<Product> products;
        try {
            products = JuiceShopSeed.products(context);
        } catch (IllegalStateException unavailable) {
            return OracleOutcome.UNKNOWN;
        }
        JuiceShopPageProbe page = probe(context);
        boolean onResultList = page.heading().equals("Search Results - " + query);
        List<String> shown = page.visibleProductNames().stream().sorted().toList();
        return onResultList && shown.equals(JuiceShopSeed.expectedSearchNames(products, query)) ? OracleOutcome.PASS : OracleOutcome.FAIL;
    }

    /** As {@link #searchResults}, and every listed product also shows its seeded price. */
    static OracleOutcome searchResultsWithPrices(ScenarioContext context, String query) {
        OracleOutcome listing = searchResults(context, query);
        if (listing != OracleOutcome.PASS) return listing;
        Map<String, BigDecimal> expected = JuiceShopSeed.expectedSearchPrices(JuiceShopSeed.products(context), query);
        JuiceShopPageProbe page = probe(context);
        boolean allPricesMatch = expected.entrySet().stream().allMatch(entry -> {
            Optional<BigDecimal> shown = page.tilePrice(entry.getKey());
            return shown.isPresent() && shown.get().compareTo(entry.getValue()) == 0;
        });
        return allPricesMatch ? OracleOutcome.PASS : OracleOutcome.FAIL;
    }

    /** PASS only when the test user's stored basket holds exactly one unit of the product and nothing else. */
    static OracleOutcome basketHoldsOnly(ScenarioContext context, String productName) {
        try {
            Product expected = JuiceShopSeed.named(JuiceShopSeed.products(context), productName);
            JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.primary());
            Optional<JuiceShopSeed.Session> session = JuiceShopSeed.login(context, JuiceShopAccounts.primary());
            if (session.isEmpty()) return OracleOutcome.UNKNOWN;
            return JuiceShopSeed.basketContents(context, session.get()).equals(Map.of(expected.id(), 1))
                    ? OracleOutcome.PASS : OracleOutcome.FAIL;
        } catch (IllegalStateException unavailable) {
            return OracleOutcome.UNKNOWN;
        }
    }

    /** PASS only when the page's own session belongs to the test user, not merely to somebody. */
    static OracleOutcome signedInAsTestUser(ScenarioContext context) {
        Optional<String> sessionOwner = probe(context).sessionEmail();
        return sessionOwner.filter(JuiceShopAccounts.primary().email()::equals).isPresent() ? OracleOutcome.PASS : OracleOutcome.FAIL;
    }

    /** PASS only when the basket page itself shows a row for the product at its seeded price. */
    static OracleOutcome basketRowPrice(ScenarioContext context, String productName) {
        BigDecimal expected;
        try {
            expected = JuiceShopSeed.named(JuiceShopSeed.products(context), productName).price();
        } catch (IllegalStateException unavailable) {
            return OracleOutcome.UNKNOWN;
        }
        JuiceShopPageProbe page = probe(context);
        boolean correct = page.awaitBasketRow(productName, Duration.ofSeconds(context.timeoutSeconds()))
                && page.displayedPrice(productName).filter(shown -> shown.compareTo(expected) == 0).isPresent();
        return correct ? OracleOutcome.PASS : OracleOutcome.FAIL;
    }
}
