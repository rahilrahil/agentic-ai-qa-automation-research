package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopPageProbe;
import com.raheel.agenticqa.applications.juiceshop.components.ProductGridComponent;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopBasketPage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.confirmatory.BaselineVerification;
import com.raheel.agenticqa.confirmatory.FaultVerification;
import com.raheel.agenticqa.confirmatory.IndependentChannel;
import com.raheel.agenticqa.confirmatory.ScenarioContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Fault and baseline verification. A fault check needs two observations through the running application: a
 * marker of the intended fault that is present, and a marker that exists only in the clean baseline that is
 * absent. Together they prove that the fault, and not a leftover of an earlier one, is what is being tested.
 */
final class JuiceShopChecks {
    private static final long SLOW_MILLIS = 6_000;
    private static final long FAST_MILLIS = 3_000;
    /** Strings that exist in the served frontend bundle only while some source fault of this study is applied. */
    private static final List<String> FRONTEND_FAULT_TEXTS = List.of("Open product search", "productSearchArea",
            "zzzz-no-product", "loginSubmit", "Add to cart", "price*2");
    private static final List<String> FRONTEND_BASELINE_TEXTS = List.of("Open search", "Click to search");

    record Timed(int status, long millis, String body) { }

    private JuiceShopChecks() { }

    private static JuiceShopPageProbe probe(ScenarioContext context) {
        return new JuiceShopPageProbe(context.driver(), context.timeoutSeconds());
    }

    private static Timed timedGet(ScenarioContext context, String base, String path) {
        long start = System.nanoTime();
        IndependentChannel.Response response = context.channel().get(JuiceShopSeed.url(base, path));
        return new Timed(response.status(), (System.nanoTime() - start) / 1_000_000, response.body());
    }

    private static Timed timedLogin(ScenarioContext context, String base) {
        long start = System.nanoTime();
        JuiceShopAccounts.Account account = JuiceShopAccounts.secondary();
        IndependentChannel.Response response = context.channel().postJson(JuiceShopSeed.url(base, "rest/user/login"),
                "{\"email\":\"" + account.email() + "\",\"password\":\"" + account.password() + "\"}");
        return new Timed(response.status(), (System.nanoTime() - start) / 1_000_000, response.body());
    }

    private static boolean frontendBundleClean(ScenarioContext context) {
        IndependentChannel.Response bundle = context.channel().get(JuiceShopSeed.url(context.directBaseUrl(), "main.js"));
        return bundle.ok() && FRONTEND_BASELINE_TEXTS.stream().allMatch(bundle.body()::contains)
                && FRONTEND_FAULT_TEXTS.stream().noneMatch(bundle.body()::contains);
    }

    private static FaultVerification result(boolean marker, boolean baselineAbsent, String detail) {
        return new FaultVerification(marker, baselineAbsent, detail);
    }

    // ----- baseline ------------------------------------------------------------------------------------

    static BaselineVerification baseline(ScenarioContext context) {
        try {
            List<JuiceShopSeed.Product> products = JuiceShopSeed.products(context);
            boolean seedIntact = JuiceShopSeed.named(products, JuiceShopIntents.APPLE_JUICE).price().compareTo(JuiceShopIntents.APPLE_JUICE_PRICE) == 0
                    && JuiceShopSeed.expectedSearchNames(products, JuiceShopIntents.QUERY).size() == 3;
            Timed search = timedGet(context, context.directBaseUrl(), "rest/products/search?q=" + JuiceShopIntents.QUERY);
            boolean searchHealthy = search.millis() < FAST_MILLIS && searchMatchesCatalogue(context, products, search);
            Timed quantities = timedGet(context, context.directBaseUrl(), "api/Quantitys/");
            JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.primary());
            boolean longPasswordWorks = JuiceShopSeed.login(context, JuiceShopAccounts.primary()).isPresent();
            boolean healthy = seedIntact && searchHealthy && quantities.status() == 200 && quantities.millis() < FAST_MILLIS && longPasswordWorks;

            JuiceShopPageProbe page = probe(context);
            new JuiceShopHomePage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
            page.awaitProductTiles(Duration.ofSeconds(context.timeoutSeconds()));
            boolean browserMarkers = frontendBundleClean(context)
                    && page.searchContainerId().filter(JuiceShopIntents.ORIGINAL_SEARCH_CONTAINER_ID::equals).isPresent()
                    && page.searchToggleLabel().filter(JuiceShopIntents.ORIGINAL_SEARCH_TOGGLE_LABEL::equals).isPresent()
                    && page.basketControlLabel(JuiceShopIntents.APPLE_JUICE).filter(JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL::equals).isPresent();
            return new BaselineVerification(healthy, browserMarkers, "seedIntact=" + seedIntact + " searchHealthy=" + searchHealthy
                    + " quantitiesMs=" + quantities.millis() + " longPasswordLogin=" + longPasswordWorks + " browserMarkers=" + browserMarkers);
        } catch (IllegalStateException unavailable) {
            return new BaselineVerification(false, false, "baseline could not be observed: " + unavailable.getMessage());
        }
    }

    /** The direct search answers with the Apple products of the catalogue at their catalogue prices. */
    private static boolean searchMatchesCatalogue(ScenarioContext context, List<JuiceShopSeed.Product> products, Timed search) {
        if (search.status() != 200) return false;
        var listed = context.channel().json(search.body()).path("data");
        if (listed.size() != JuiceShopSeed.expectedSearchNames(products, JuiceShopIntents.QUERY).size()) return false;
        for (var item : listed) {
            if (item.path("price").decimalValue().compareTo(JuiceShopSeed.named(products, item.path("name").asText()).price()) != 0) return false;
        }
        return true;
    }

    // ----- source faults observed in the page ----------------------------------------------------------

    static FaultVerification searchToggleRelabelled(ScenarioContext context) {
        openHome(context);
        Optional<String> label = probe(context).searchToggleLabel();
        return result(label.filter("Open product search"::equals).isPresent(),
                label.filter(JuiceShopIntents.ORIGINAL_SEARCH_TOGGLE_LABEL::equals).isEmpty(), "search toggle label=" + label.orElse("none"));
    }

    static FaultVerification searchContainerRenamed(ScenarioContext context) {
        openHome(context);
        Optional<String> id = probe(context).searchContainerId();
        return result(id.filter("productSearchArea"::equals).isPresent(),
                id.filter(JuiceShopIntents.ORIGINAL_SEARCH_CONTAINER_ID::equals).isEmpty(), "search container id=" + id.orElse("none"));
    }

    static FaultVerification basketControlRelabelled(ScenarioContext context) {
        openHome(context);
        JuiceShopPageProbe page = probe(context);
        page.awaitProductTiles(Duration.ofSeconds(context.timeoutSeconds()));
        Optional<String> changed = page.basketControlLabel(JuiceShopIntents.APPLE_JUICE);
        Optional<String> neighbour = page.basketControlLabel("Apple Pomace");
        return result(changed.filter("Add to cart"::equals).isPresent() && neighbour.filter(JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL::equals).isPresent(),
                changed.filter(JuiceShopIntents.ORIGINAL_BASKET_BUTTON_LABEL::equals).isEmpty(),
                "basket control labels: Apple Juice=" + changed.orElse("none") + ", Apple Pomace=" + neighbour.orElse("none"));
    }

    static FaultVerification loginControlRenamed(ScenarioContext context) {
        openHome(context);
        context.driver().get(JuiceShopSeed.url(context.browserBaseUrl(), "#/login"));
        Optional<String> id = awaitSubmitControl(context);
        return result(id.filter("loginSubmit"::equals).isPresent(), id.filter(JuiceShopIntents.ORIGINAL_LOGIN_BUTTON_ID::equals).isEmpty(),
                "login submit control id=" + id.orElse("none"));
    }

    private static Optional<String> awaitSubmitControl(ScenarioContext context) {
        JuiceShopPageProbe page = probe(context);
        long deadline = System.nanoTime() + Duration.ofSeconds(context.timeoutSeconds()).toNanos();
        Optional<String> id = page.submitControlId();
        while (id.isEmpty() && System.nanoTime() < deadline) {
            pause();
            id = page.submitControlId();
        }
        return id;
    }

    static FaultVerification appleSearchEmpty(ScenarioContext context) {
        JuiceShopHomePage home = openHome(context);
        home.productSearch().searchFor(JuiceShopIntents.QUERY);
        JuiceShopPageProbe page = probe(context);
        int expected = JuiceShopSeed.expectedSearchNames(JuiceShopSeed.products(context), JuiceShopIntents.QUERY).size();
        boolean empty = page.emptyResultShown() && page.visibleProductNames().isEmpty();
        return result(empty && expected > 0, page.visibleProductNames().stream().noneMatch(JuiceShopIntents.APPLE_JUICE::equals),
                "search shows " + page.visibleProductNames().size() + " tiles; catalogue lists " + expected + " Apple products");
    }

    static FaultVerification searchPriceRounded(ScenarioContext context) {
        openHome(context).productSearch().searchFor(JuiceShopIntents.QUERY);
        Optional<BigDecimal> shown = probe(context).tilePrice(JuiceShopIntents.APPLE_JUICE);
        BigDecimal rounded = JuiceShopIntents.APPLE_JUICE_PRICE.setScale(0, RoundingMode.HALF_UP);
        return result(shown.filter(price -> price.compareTo(rounded) == 0).isPresent(),
                shown.filter(price -> price.compareTo(JuiceShopIntents.APPLE_JUICE_PRICE) == 0).isEmpty(),
                "Apple Juice tile price=" + shown.map(BigDecimal::toPlainString).orElse("none"));
    }

    static FaultVerification basketRowPriceDoubled(ScenarioContext context) {
        JuiceShopHomePage home = openHome(context);
        home.productSearch().searchFor(JuiceShopIntents.QUERY);
        new ProductGridComponent(context.driver(), context.timeoutSeconds()).addToBasket(JuiceShopIntents.APPLE_JUICE);
        new JuiceShopBasketPage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
        Optional<BigDecimal> shown = probe(context).awaitDisplayedPrice(JuiceShopIntents.APPLE_JUICE, Duration.ofSeconds(context.timeoutSeconds()));
        BigDecimal doubled = JuiceShopIntents.APPLE_JUICE_PRICE.multiply(BigDecimal.valueOf(2));
        return result(shown.filter(price -> price.compareTo(doubled) == 0).isPresent(),
                shown.filter(price -> price.compareTo(JuiceShopIntents.APPLE_JUICE_PRICE) == 0).isEmpty(),
                "basket row price=" + shown.map(BigDecimal::toPlainString).orElse("none"));
    }

    // ----- source faults observed through the application's API ----------------------------------------

    static FaultVerification searchAnswersSlowly(ScenarioContext context) {
        Timed search = timedGet(context, context.browserBaseUrl(), "rest/products/search?q=" + JuiceShopIntents.QUERY);
        return result(search.status() == 200 && search.millis() >= SLOW_MILLIS, search.millis() >= FAST_MILLIS,
                "search answered with " + search.status() + " after " + search.millis() + " ms");
    }

    static FaultVerification longPasswordsRejected(ScenarioContext context) {
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.primary());
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.secondary());
        boolean longAccepted = JuiceShopSeed.login(context, JuiceShopAccounts.primary()).isPresent();
        boolean shortAccepted = JuiceShopSeed.login(context, JuiceShopAccounts.secondary()).isPresent();
        return result(!longAccepted && shortAccepted, !longAccepted,
                "sign-in with the long password accepted=" + longAccepted + ", with the short password accepted=" + shortAccepted);
    }

    // ----- faults injected by the proxy ----------------------------------------------------------------

    static FaultVerification quantitiesAnswerSlowly(ScenarioContext context) {
        Timed viaBrowserPath = timedGet(context, context.browserBaseUrl(), "api/Quantitys/");
        Timed direct = timedGet(context, context.directBaseUrl(), "api/Quantitys/");
        return result(viaBrowserPath.status() == 200 && viaBrowserPath.millis() >= SLOW_MILLIS,
                viaBrowserPath.millis() >= FAST_MILLIS && direct.millis() < FAST_MILLIS && frontendBundleClean(context),
                "quantities via browser path " + viaBrowserPath.millis() + " ms, direct " + direct.millis() + " ms");
    }

    static FaultVerification partialSearchPage(ScenarioContext context) {
        JuiceShopFaultWindow.arm(context);
        Timed viaBrowserPath = timedGet(context, context.browserBaseUrl(), "rest/products/search?q=");
        Timed quantities = timedGet(context, context.browserBaseUrl(), "api/Quantitys/");
        int served = context.channel().json(viaBrowserPath.body()).path("data").size();
        int seeded = JuiceShopSeed.products(context).size();
        return result(viaBrowserPath.status() == 200 && served > 0 && served < seeded && quantities.millis() >= SLOW_MILLIS,
                served < seeded && frontendBundleClean(context),
                "search page via browser path lists " + served + " of " + seeded + " products; quantities " + quantities.millis() + " ms");
    }

    static FaultVerification applicationUnreachableViaBrowserPath(ScenarioContext context) {
        int viaBrowserPath = context.channel().get(JuiceShopSeed.url(context.browserBaseUrl(), "api/Products")).status();
        int direct = context.channel().get(JuiceShopSeed.url(context.directBaseUrl(), "api/Products")).status();
        return result(viaBrowserPath == -1 && direct == 200, viaBrowserPath != 200 && frontendBundleClean(context),
                "browser path status=" + viaBrowserPath + ", direct status=" + direct);
    }

    static FaultVerification searchAnswers503(ScenarioContext context) {
        JuiceShopFaultWindow.arm(context);
        int viaBrowserPath = context.channel().get(JuiceShopSeed.url(context.browserBaseUrl(), "rest/products/search?q=")).status();
        int direct = context.channel().get(JuiceShopSeed.url(context.directBaseUrl(), "rest/products/search?q=")).status();
        return result(viaBrowserPath == 503 && direct == 200, viaBrowserPath != 200 && frontendBundleClean(context),
                "search via browser path status=" + viaBrowserPath + ", direct status=" + direct);
    }

    static FaultVerification quantitiesUnreachableViaBrowserPath(ScenarioContext context) {
        int viaBrowserPath = context.channel().get(JuiceShopSeed.url(context.browserBaseUrl(), "api/Quantitys/")).status();
        int direct = context.channel().get(JuiceShopSeed.url(context.directBaseUrl(), "api/Quantitys/")).status();
        return result(viaBrowserPath == -1 && direct == 200, viaBrowserPath != 200 && frontendBundleClean(context),
                "quantities via browser path status=" + viaBrowserPath + ", direct status=" + direct);
    }

    static FaultVerification loginAnswersSlowly(ScenarioContext context) {
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), JuiceShopAccounts.secondary());
        Timed viaBrowserPath = timedLogin(context, context.browserBaseUrl());
        Timed direct = timedLogin(context, context.directBaseUrl());
        return result(viaBrowserPath.status() == 200 && viaBrowserPath.millis() >= SLOW_MILLIS,
                viaBrowserPath.millis() >= FAST_MILLIS && direct.millis() < FAST_MILLIS && frontendBundleClean(context),
                "sign-in via browser path " + viaBrowserPath.millis() + " ms, direct " + direct.millis() + " ms");
    }

    /**
     * A token obtained before the window is started stops being accepted by the basket API, while signing in
     * again yields a working one: the fault is a lost session, not a lost user or a broken API.
     */
    static FaultVerification sessionLostMidFlow(ScenarioContext context) {
        JuiceShopAccounts.Account account = JuiceShopAccounts.secondary();
        JuiceShopAccounts.ensureExists(context.channel(), context.directBaseUrl(), account);
        Optional<JuiceShopSeed.Session> before = loginVia(context, account);
        if (before.isEmpty()) return result(false, false, "sign-in through the browser path failed");
        boolean validBefore = basketStatus(context, before.get()) == 200;
        JuiceShopFaultWindow.arm(context);
        int afterLoss = basketStatus(context, before.get());
        Optional<JuiceShopSeed.Session> renewed = loginVia(context, account);
        boolean renewedWorks = renewed.isPresent() && basketStatus(context, renewed.get()) == 200;
        return result(validBefore && afterLoss == 401 && renewedWorks, afterLoss != 200 && frontendBundleClean(context),
                "old token: before=" + (validBefore ? 200 : "rejected") + " after=" + afterLoss + "; renewed token accepted=" + renewedWorks);
    }

    private static Optional<JuiceShopSeed.Session> loginVia(ScenarioContext context, JuiceShopAccounts.Account account) {
        String body = "{\"email\":\"" + account.email() + "\",\"password\":\"" + account.password() + "\"}";
        IndependentChannel.Response response = context.channel().postJson(JuiceShopSeed.url(context.browserBaseUrl(), "rest/user/login"), body);
        var authentication = context.channel().json(response.body()).path("authentication");
        return response.ok() && authentication.hasNonNull("token")
                ? Optional.of(new JuiceShopSeed.Session(authentication.path("token").asText(), authentication.path("bid").asText()))
                : Optional.empty();
    }

    private static int basketStatus(ScenarioContext context, JuiceShopSeed.Session session) {
        return context.channel().get(JuiceShopSeed.url(context.browserBaseUrl(), "rest/basket/" + session.basketId()), session.token()).status();
    }

    private static JuiceShopHomePage openHome(ScenarioContext context) {
        return new JuiceShopHomePage(context.driver(), context.timeoutSeconds()).open(context.browserBaseUrl());
    }

    private static void pause() {
        try {
            Thread.sleep(250);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while checking the fault", interrupted);
        }
    }
}
