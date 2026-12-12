package com.raheel.agenticqa.applications.juiceshop.components;

import com.raheel.agenticqa.applications.common.BaseComponent;
import java.net.URI;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

/** The sign-in state and visitor notices the shop keeps in the browser. */
public final class JuiceShopBrowserSession extends BaseComponent {
    private static final String WELCOME_BANNER_COOKIE = "welcomebanner_status";
    private static final String COOKIE_NOTICE_COOKIE = "cookieconsent_status";
    private static final String DISMISSED = "dismiss";
    private static final String STATIC_RESOURCE = "assets/public/favicon_js.ico";

    public JuiceShopBrowserSession(WebDriver driver, int timeoutSeconds) {
        super(driver, timeoutSeconds);
    }

    /** Forgets the stored token and basket id, which leaves the browser in the state of an anonymous visitor. */
    public void discard() {
        ((JavascriptExecutor) driver).executeScript(
                "window.localStorage.removeItem('token'); window.sessionStorage.removeItem('bid');"
                        + "document.cookie = 'token=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/';");
    }

    /**
     * Makes the browser a returning visitor who has already dismissed the welcome dialog and the cookie notice,
     * which is the state the shop itself records when a person closes them.
     *
     * <p>The shop opens the welcome dialog only after an application-configuration response arrives, so a
     * freshly started browser sees it at an unpredictable moment and it can cover any control a flow or a
     * recovery is about to click. That made flow and action outcomes depend on server latency rather than on
     * the injected fault. A static resource is loaded first because a cookie can be set only on a page of the
     * shop's host; when the shop cannot be reached at all there is nothing to dismiss and the call does nothing.
     */
    public void acknowledgeNotices(String shopBaseUrl) {
        try {
            if (hasNoticeCookies() && isOnShopHost(shopBaseUrl)) return;
            if (!isOnShopHost(shopBaseUrl)) driver.get(shopBaseUrl.replaceAll("/+$", "") + "/" + STATIC_RESOURCE);
            driver.manage().addCookie(new Cookie.Builder(WELCOME_BANNER_COOKIE, DISMISSED).path("/").build());
            driver.manage().addCookie(new Cookie.Builder(COOKIE_NOTICE_COOKIE, DISMISSED).path("/").build());
        } catch (WebDriverException unreachableShop) {
            // An unreachable shop shows no notices; the flow reports the unreachable shop itself.
        }
    }

    private boolean hasNoticeCookies() {
        return driver.manage().getCookieNamed(WELCOME_BANNER_COOKIE) != null
                && driver.manage().getCookieNamed(COOKIE_NOTICE_COOKIE) != null;
    }

    private boolean isOnShopHost(String shopBaseUrl) {
        String current = driver.getCurrentUrl();
        if (current == null || !current.startsWith("http")) return false;
        return URI.create(current).getAuthority().equals(URI.create(shopBaseUrl).getAuthority());
    }
}
