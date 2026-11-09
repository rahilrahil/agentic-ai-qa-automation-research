package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.common.ApplicationCatalog;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.context.ScenarioContext;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/** Thin steps delegate Selenium behavior to application adapters and granular Page Objects. */
public final class UiSmokeSteps {
    private final DriverManager drivers;
    private final ScenarioContext context;
    private final ApplicationCatalog catalog = new ApplicationCatalog();
    private final FrameworkConfig config = new ConfigLoader().load();

    public UiSmokeSteps(DriverManager drivers, ScenarioContext context) {
        this.drivers = drivers;
        this.context = context;
    }

    @Given("the {word} application is selected")
    public void selectApplication(String application) {
        context.selectApplication(ApplicationUnderTest.valueOf(application));
    }

    @When("I open the selected baseline application")
    public void openBaselineApplication() {
        adapter().openBaseline(drivers.current(), config);
    }

    @Then("the selected baseline should be ready")
    public void verifyBaselineApplication() {
        assertThat(adapter().baselineIsReady(drivers.current(), config)).isTrue();
    }

    private ApplicationAdapter adapter() {
        return catalog.adapter(context.application());
    }
}

