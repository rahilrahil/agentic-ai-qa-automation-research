package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.petclinic.pages.PetClinicAddOwnerPage;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** BDD steps for PetClinic add-owner form; fields and browser waits stay in the page object. */
public final class PetClinicOwnerCreationSteps {
    private final DriverManager drivers;
    private final FrameworkConfig config = new ConfigLoader().load();
    private PetClinicAddOwnerPage page;
    private boolean submitted;

    // Generated per-run to avoid duplicate seed conflicts.
    private String firstName;
    private String lastName;

    public PetClinicOwnerCreationSteps(DriverManager drivers) { this.drivers = drivers; }

    @Given("the PetClinic add-owner form is open")
    public void openAddOwnerForm() {
        String baseUrl = config.application(ApplicationUnderTest.SPRING_PET_CLINIC).baseUrl();
        page = new PetClinicAddOwnerPage(drivers.current(), config.runtime().standardTimeoutSeconds())
                .open(baseUrl);
        firstName = "Test";
        lastName = "Owner" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    }

    @Then("the PetClinic add-owner form should be ready")
    public void formReady() { assertThat(page.isReady()).isTrue(); }

    @When("I submit the completed add-owner form")
    public void submitOwnerForm() {
        submitted = page.addOwner(firstName, lastName, "123 Test Street", "Testville", "0123456789");
    }

    @Then("the new PetClinic owner should be saved")
    public void ownerSaved() { assertThat(submitted).isTrue(); }
}
