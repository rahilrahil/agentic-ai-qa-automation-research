package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.scenarios.registry.ScenarioRegisterLoader;
import com.raheel.agenticqa.scenarios.registry.ScenarioRegisterValidator;
import com.raheel.agenticqa.scenarios.registry.ValidationResult;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

public final class FoundationSteps {
    private FrameworkConfig config;
    private ValidationResult validation;

    @Given("framework configuration is loaded")
    public void loadFrameworkConfiguration() {
        config = new ConfigLoader().load();
    }

    @When("the development scenario register is validated")
    public void validateDevelopmentRegister() {
        validation = new ScenarioRegisterValidator().validate(
                new ScenarioRegisterLoader().loadClasspath(config.scenarioRegister()));
    }

    @Then("the register has no validation errors")
    public void verifyRegister() {
        assertThat(validation.issues()).isEmpty();
    }
}

