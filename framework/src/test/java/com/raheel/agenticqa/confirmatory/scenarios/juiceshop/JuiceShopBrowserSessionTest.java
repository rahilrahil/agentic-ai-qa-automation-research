package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.raheel.agenticqa.applications.juiceshop.components.JuiceShopBrowserSession;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

/** The notice cookies must be set once per browser, only on a page of the shop's host, and never fail a flow. */
class JuiceShopBrowserSessionTest {
    private static final String SHOP = "http://localhost:3100/";

    /** A driver double that records navigation and cookies; no browser is started. */
    private static final class RecordingDriver {
        String currentUrl = "about:blank";
        boolean shopReachable = true;
        final List<String> visited = new ArrayList<>();
        final Map<String, Cookie> cookies = new HashMap<>();

        WebDriver asDriver() {
            WebDriver.Options options = (WebDriver.Options) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {WebDriver.Options.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "addCookie" -> { cookies.put(((Cookie) args[0]).getName(), (Cookie) args[0]); yield null; }
                        case "getCookieNamed" -> cookies.get((String) args[0]);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            return (WebDriver) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {WebDriver.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getCurrentUrl" -> currentUrl;
                        case "manage" -> options;
                        case "get" -> {
                            if (!shopReachable) throw new WebDriverException("net::ERR_CONNECTION_REFUSED");
                            visited.add((String) args[0]);
                            currentUrl = (String) args[0];
                            yield null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    @Test
    void freshBrowserLoadsAStaticShopResourceAndDismissesBothNotices() {
        RecordingDriver driver = new RecordingDriver();

        new JuiceShopBrowserSession(driver.asDriver(), 5).acknowledgeNotices(SHOP);

        assertEquals(List.of("http://localhost:3100/assets/public/favicon_js.ico"), driver.visited);
        assertEquals("dismiss", driver.cookies.get("welcomebanner_status").getValue());
        assertEquals("dismiss", driver.cookies.get("cookieconsent_status").getValue());
    }

    @Test
    void secondCallOnTheShopHostChangesNothing() {
        RecordingDriver driver = new RecordingDriver();
        JuiceShopBrowserSession session = new JuiceShopBrowserSession(driver.asDriver(), 5);
        session.acknowledgeNotices(SHOP);
        driver.visited.clear();

        session.acknowledgeNotices(SHOP);

        assertTrue(driver.visited.isEmpty());
    }

    @Test
    void unreachableShopIsLeftToTheFlowToReport() {
        RecordingDriver driver = new RecordingDriver();
        driver.shopReachable = false;

        assertDoesNotThrow(() -> new JuiceShopBrowserSession(driver.asDriver(), 5).acknowledgeNotices(SHOP));
        assertTrue(driver.cookies.isEmpty());
    }
}
