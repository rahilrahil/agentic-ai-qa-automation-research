package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.juiceshop.workflows.JuiceShopCheckoutWorkflow;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** Thin BDD glue: orchestration is reusable production code, not duplicated in step methods. */
public final class JuiceShopCheckoutSteps {
    private final DriverManager drivers;
    private final FrameworkConfig config = new ConfigLoader().load();
    private final JuiceShopCheckoutWorkflow workflow = new JuiceShopCheckoutWorkflow();

    public JuiceShopCheckoutSteps(DriverManager drivers) { this.drivers = drivers; }

    @io.cucumber.java.en.Given("I start a new Juice Shop checkout session")
    public void startSession() { workflow.start(drivers.current(), config); }

    @When("I search for Apple products")
    public void searchApple() { workflow.searchForApple(); }

    @When("I open the Apple Juice product details")
    public void openDetails() { workflow.openAppleJuiceDetails(); }

    @When("I add the Apple Juice product to the basket")
    public void addToBasket() { workflow.addAppleJuiceToBasket(); }

    @When("I register a new generated Juice Shop user")
    public void registerUser() { workflow.registerGeneratedAccount(); }

    @When("I sign in with the generated Juice Shop user")
    public void signIn() { workflow.signInGeneratedAccount(); }

    @When("I complete the authenticated checkout")
    public void completeCheckout() { workflow.completeAuthenticatedCheckout(); }

    @Then("the dynamic order completion should be confirmed")
    public void verifyCheckout() { assertThat(workflow.orderCompleted()).isTrue(); }
}
