package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.fasterxml.jackson.databind.JsonNode;
import com.raheel.agenticqa.confirmatory.IndependentChannel;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Expected values of the oracles, taken from the application's own catalogue and accounts through the direct
 * channel. They never come from the search endpoint or the page under test: a search result is computed here
 * from the product list, so a defect in the search cannot make the expectation wrong in the same way.
 */
final class JuiceShopSeed {
    private static final int MINIMUM_SEEDED_PRODUCTS = 40;

    record Product(int id, String name, String description, BigDecimal price) { }

    record Session(String token, String basketId) { }

    private JuiceShopSeed() { }

    static String url(String base, String path) {
        return (base.endsWith("/") ? base : base + "/") + path;
    }

    /** The seeded catalogue as served by the direct address. */
    static List<Product> products(ScenarioContext context) {
        IndependentChannel.Response response = context.channel().get(url(context.directBaseUrl(), "api/Products"));
        if (!response.ok()) throw new IllegalStateException("catalogue unavailable (" + response.status() + ")");
        List<Product> products = new ArrayList<>();
        for (JsonNode item : context.channel().json(response.body()).path("data")) {
            products.add(new Product(item.path("id").asInt(), item.path("name").asText(), item.path("description").asText(),
                    item.path("price").decimalValue()));
        }
        if (products.size() < MINIMUM_SEEDED_PRODUCTS) throw new IllegalStateException("catalogue is not seeded");
        return products;
    }

    /** Names of the products whose name or description contains the query, ignoring case; this is what a correct search lists. */
    static List<String> expectedSearchNames(List<Product> products, String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        return products.stream()
                .filter(product -> product.name().toLowerCase(Locale.ROOT).contains(needle)
                        || product.description().toLowerCase(Locale.ROOT).contains(needle))
                .map(Product::name).sorted().toList();
    }

    static Map<String, BigDecimal> expectedSearchPrices(List<Product> products, String query) {
        List<String> names = expectedSearchNames(products, query);
        Map<String, BigDecimal> prices = new TreeMap<>();
        products.stream().filter(product -> names.contains(product.name())).forEach(product -> prices.put(product.name(), product.price()));
        return prices;
    }

    static Product named(List<Product> products, String name) {
        return products.stream().filter(product -> product.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalStateException("seeded product is missing: " + name));
    }

    /** Signs the account in through the direct address; empty when the application refuses the credentials. */
    static Optional<Session> login(ScenarioContext context, JuiceShopAccounts.Account account) {
        String body = "{\"email\":\"" + account.email() + "\",\"password\":\"" + account.password() + "\"}";
        IndependentChannel.Response response = context.channel().postJson(url(context.directBaseUrl(), "rest/user/login"), body);
        if (!response.ok()) return Optional.empty();
        JsonNode authentication = context.channel().json(response.body()).path("authentication");
        if (!authentication.hasNonNull("token")) return Optional.empty();
        return Optional.of(new Session(authentication.path("token").asText(), authentication.path("bid").asText()));
    }

    /** Product id to quantity of the signed-in user's basket as stored by the application. */
    static Map<Integer, Integer> basketContents(ScenarioContext context, Session session) {
        IndependentChannel.Response response = context.channel()
                .get(url(context.directBaseUrl(), "rest/basket/" + session.basketId()), session.token());
        if (!response.ok()) throw new IllegalStateException("basket unavailable (" + response.status() + ")");
        Map<Integer, Integer> contents = new TreeMap<>();
        for (JsonNode product : context.channel().json(response.body()).path("data").path("Products")) {
            contents.put(product.path("id").asInt(), product.path("BasketItem").path("quantity").asInt());
        }
        return contents;
    }
}
