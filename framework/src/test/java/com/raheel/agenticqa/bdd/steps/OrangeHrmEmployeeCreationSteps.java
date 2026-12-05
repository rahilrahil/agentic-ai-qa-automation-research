package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.orangehrm.workflows.OrangeHrmEmployeeCreationWorkflow;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.core.browser.DriverManager;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** Browser steps call employee intent methods while the Page Objects own locators. */
public final class OrangeHrmEmployeeCreationSteps {
    private final DriverManager drivers;
    private final OrangeHrmEmployeeCreationWorkflow workflow = new OrangeHrmEmployeeCreationWorkflow();

    public OrangeHrmEmployeeCreationSteps(DriverManager drivers) { this.drivers = drivers; }

    @Given("I am signed in to OrangeHRM for employee creation")
    public void signIn() { workflow.login(drivers.current(), new ConfigLoader().load()); }

    @When("I open the OrangeHRM Add Employee form")
    public void openForm() { workflow.openForm(); }

    @Then("the OrangeHRM Add Employee form should be ready")
    public void formReady() { assertThat(workflow.formReady()).isTrue(); }

    @When("I enter a generated employee name")
    public void enterName() { workflow.enterGeneratedName(); }

    @When("I submit the OrangeHRM employee form")
    public void submit() { workflow.submit(); }

    @Then("the generated employee personal details should open")
    public void personalDetails() {
        assertThat(workflow.personalDetailsOpened()).isTrue();
        assertThat(workflow.generatedName()).isNotBlank();
    }
}
