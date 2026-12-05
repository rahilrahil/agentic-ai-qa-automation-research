package com.raheel.agenticqa.applications.juiceshop.workflows;

import com.raheel.agenticqa.applications.juiceshop.data.JuiceShopCheckoutData;
import com.raheel.agenticqa.applications.juiceshop.data.JuiceShopCheckoutDataGenerator;
import com.raheel.agenticqa.applications.juiceshop.data.TestUserExcelStore;
import com.raheel.agenticqa.applications.juiceshop.pages.*;
import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.WebDriver;

import java.nio.file.Path;

/** Complete checkout business flow; individual browser interactions remain in granular pages. */
public final class JuiceShopCheckoutWorkflow {
    private final JuiceShopCheckoutDataGenerator dataGenerator = new JuiceShopCheckoutDataGenerator();
    private final TestUserExcelStore userStore = new TestUserExcelStore();
    private WebDriver driver;
    private FrameworkConfig config;
    private JuiceShopCheckoutData data;
    private boolean orderCompleted;

    public void start(WebDriver driver, FrameworkConfig config) {
        this.driver = driver;
        this.config = config;
        this.data = dataGenerator.generate(config.testData().juiceShop());
        this.orderCompleted = false;
        home().open(baseUrl());
    }

    public void searchForApple() {
        home().productSearch().searchFor("Apple");
        if (!home().productGrid().containsVisibleProductNamed("Apple Juice (1000ml)")) {
            throw new IllegalStateException("Apple Juice (1000ml) was not returned by the dynamic search");
        }
    }

    public void openAppleJuiceDetails() {
        home().productGrid().openDetails("Apple Juice (1000ml)");
        driver.findElement(org.openqa.selenium.By.cssSelector("button[aria-label='Close Dialog']")).click();
    }

    public void addAppleJuiceToBasket() {
        home().productGrid().addToBasket("Apple Juice (1000ml)");
    }

    public void registerGeneratedAccount() {
        new JuiceShopRegistrationPage(driver, timeout()).open(baseUrl())
                .register(data.email(), data.password(), data.securityQuestion(), data.securityAnswer());
        userStore.appendCreatedUser(Path.of(config.testData().usersWorkbook()), data);
    }

    public void signInGeneratedAccount() {
        new JuiceShopLoginPage(driver, timeout()).open(baseUrl()).loginAs(data.email(), data.password());
    }

    public void completeAuthenticatedCheckout() {
        int timeout = timeout();
        String baseUrl = baseUrl();
        JuiceShopHomePage authenticatedHome = home().open(baseUrl);
        JuiceShopBasketPage basket = new JuiceShopBasketPage(driver, timeout).open(baseUrl);
        // The application intentionally isolates anonymous and authenticated baskets. Re-add the
        // same selected product after signup when the authenticated basket is empty.
        if (!basket.containsProduct("Apple Juice (1000ml)")) {
            authenticatedHome.productSearch().searchFor("Apple");
            authenticatedHome.productGrid().addToBasket("Apple Juice (1000ml)");
            basket.open(baseUrl);
        }
        if (!basket.containsProduct("Apple Juice (1000ml)")) throw new IllegalStateException("Selected product was not present in authenticated basket");
        basket.checkout();
        new JuiceShopAddressPage(driver, timeout).createAndSelect(data);
        new JuiceShopDeliveryPage(driver, timeout).selectStandardAndContinue();
        new JuiceShopPaymentPage(driver, timeout).addCardAndContinue(config.testData().juiceShop());
        JuiceShopOrderSummaryPage summary = new JuiceShopOrderSummaryPage(driver, timeout);
        summary.placeOrder();
        if (!summary.successVisible()) throw new IllegalStateException("Order completion confirmation was not visible");
        orderCompleted = true;
    }

    public boolean orderCompleted() { return orderCompleted; }
    private int timeout() { return config.runtime().standardTimeoutSeconds(); }
    private String baseUrl() { return config.applications().juiceShop().baseUrl(); }
    private JuiceShopHomePage home() { return new JuiceShopHomePage(driver, timeout()); }
}
