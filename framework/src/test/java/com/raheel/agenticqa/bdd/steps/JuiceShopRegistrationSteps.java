package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.juiceshop.workflows.JuiceShopRegistrationWorkflow;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.core.browser.DriverManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** BDD steps expose form intent; fields and browser waits stay in the page object. */
public final class JuiceShopRegistrationSteps {
    private final DriverManager drivers;
    private final JuiceShopRegistrationWorkflow workflow = new JuiceShopRegistrationWorkflow();

    public JuiceShopRegistrationSteps(DriverManager drivers) { this.drivers = drivers; }

    @Given("a fresh generated Juice Shop registration form is open")
    public void openRegistration() { workflow.start(drivers.current(), new ConfigLoader().load()); }

    @Then("the Juice Shop registration form should be ready")
    public void formReady() { assertThat(workflow.ready()).isTrue(); }

    @When("I enter the generated registration identity")
    public void enterIdentity() { workflow.enterIdentity(); }

    @When("I enter the configured security question and generated answer")
    public void enterSecurityAnswer() { workflow.enterSecurityAnswer(); }

    @When("I submit the completed registration form")
    public void submit() { workflow.submit(); }

    @Then("the generated Juice Shop account should be registered")
    public void registered() { assertThat(workflow.submitted()).isTrue(); }

    @When("I sign in with the newly registered account")
    public void signIn() { workflow.signIn(); }

    @Then("the newly registered Juice Shop session should be authenticated")
    public void authenticated() {
        assertThat(drivers.current().getCurrentUrl()).doesNotContain("#/login");
    }
}
