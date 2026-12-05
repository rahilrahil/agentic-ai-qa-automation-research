@ui @juiceshop @registration
Feature: Juice Shop generated customer registration
  Each successful submission uses a fresh generated identity.

  @registration-journey
  Scenario: Complete registration form submission and first sign-in
    Given a fresh generated Juice Shop registration form is open
    Then the Juice Shop registration form should be ready
    When I enter the generated registration identity
    And I enter the configured security question and generated answer
    And I submit the completed registration form
    Then the generated Juice Shop account should be registered
    When I sign in with the newly registered account
    Then the newly registered Juice Shop session should be authenticated

  @registration-form
  Scenario: Registration form is available to a new customer
    Given a fresh generated Juice Shop registration form is open
    Then the Juice Shop registration form should be ready

  @registration-submit
  Scenario: Completed registration form creates a new customer
    Given a fresh generated Juice Shop registration form is open
    When I enter the generated registration identity
    And I enter the configured security question and generated answer
    And I submit the completed registration form
    Then the generated Juice Shop account should be registered
