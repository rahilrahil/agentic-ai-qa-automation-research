package com.raheel.agenticqa.applications.juiceshop.workflows;

import com.raheel.agenticqa.applications.juiceshop.data.JuiceShopCheckoutData;
import com.raheel.agenticqa.applications.juiceshop.data.JuiceShopCheckoutDataGenerator;
import com.raheel.agenticqa.applications.juiceshop.data.TestUserExcelStore;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopLoginPage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopHomePage;
import com.raheel.agenticqa.applications.juiceshop.pages.JuiceShopRegistrationPage;
import com.raheel.agenticqa.config.FrameworkConfig;
import org.openqa.selenium.WebDriver;

import java.nio.file.Path;

/** One generated registration per scenario; the same credentials are used for verification. */
public final class JuiceShopRegistrationWorkflow {
    private final JuiceShopCheckoutDataGenerator generator = new JuiceShopCheckoutDataGenerator();
    private final TestUserExcelStore store = new TestUserExcelStore();
    private WebDriver driver;
    private FrameworkConfig config;
    private JuiceShopCheckoutData data;
    private boolean submitted;

    public void start(WebDriver driver, FrameworkConfig config) {
        this.driver = driver;
        this.config = config;
        this.data = generator.generate(config.testData().juiceShop());
        this.submitted = false;
        String baseUrl = config.applications().juiceShop().baseUrl();
        new JuiceShopHomePage(driver, config.runtime().standardTimeoutSeconds()).open(baseUrl);
        page().open(baseUrl);
    }

    public boolean ready() { return page().isReady(); }

    public void enterIdentity() { page().fillIdentity(data.email(), data.password()); }

    public void enterSecurityAnswer() {
        page().selectSecurityQuestionAndAnswer(data.securityQuestion(), data.securityAnswer());
    }

    public void submit() {
        page().submit();
        submitted = page().registrationSucceeded();
        if (submitted) store.appendCreatedUser(Path.of(config.testData().usersWorkbook()), data);
    }

    public boolean submitted() { return submitted; }

    public void signIn() {
        new JuiceShopLoginPage(driver, config.runtime().standardTimeoutSeconds())
                .open(config.applications().juiceShop().baseUrl())
                .loginAs(data.email(), data.password());
    }

    private JuiceShopRegistrationPage page() {
        return new JuiceShopRegistrationPage(driver, config.runtime().standardTimeoutSeconds());
    }
}
