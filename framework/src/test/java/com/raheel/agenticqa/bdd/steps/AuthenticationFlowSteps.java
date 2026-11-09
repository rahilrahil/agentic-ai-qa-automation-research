package com.raheel.agenticqa.bdd.steps;

import com.raheel.agenticqa.applications.common.ApplicationAdapter;
import com.raheel.agenticqa.applications.common.ApplicationCatalog;
import com.raheel.agenticqa.config.ConfigLoader;
import com.raheel.agenticqa.config.Credentials;
import com.raheel.agenticqa.config.CredentialsProvider;
import com.raheel.agenticqa.config.FrameworkConfig;
import com.raheel.agenticqa.core.browser.DriverManager;
import com.raheel.agenticqa.core.context.ScenarioContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shared BDD steps delegate all application-specific behavior to the selected adapter.
 */
public final class AuthenticationFlowSteps {
    private final DriverManager drivers;
    private final ScenarioContext context;
    private final ApplicationCatalog catalog = new ApplicationCatalog();
    private final FrameworkConfig config = new ConfigLoader().load();
    private final CredentialsProvider credentialsProvider = new CredentialsProvider();

    public AuthenticationFlowSteps(DriverManager drivers, ScenarioContext context) {
        this.drivers = drivers;
        this.context = context;
    }

    @When("I sign in to the selected application")
    public void signIn() {
        Credentials credentials = credentialsProvider.load(config.application(context.application()));
        adapter().login(drivers.current(), config, credentials);
    }

    @Then("the authenticated session should be ready")
    public void verifyAuthenticatedSession() {
        assertThat(adapter().authenticatedSessionIsReady(drivers.current(), config)).isTrue();
    }

    @When("I perform the selected application basic flow")
    public void performBasicFlow() {
        adapter().performBasicFlow(drivers.current(), config);
    }

    @Then("the selected application basic flow should succeed")
    public void verifyBasicFlow() {
        assertThat(adapter().basicFlowSucceeded(drivers.current(), config)).isTrue();
    }

    @When("I sign out of the selected application")
    public void signOut() {
        adapter().logout(drivers.current(), config);
    }

    @Then("the logged-out session should be ready")
    public void verifyLoggedOutSession() {
        assertThat(adapter().loggedOutSessionIsReady(drivers.current(), config)).isTrue();
    }

    private ApplicationAdapter adapter() {
        return catalog.adapter(context.application());
    }
}

