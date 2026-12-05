@ui @orangehrm @employee-creation
Feature: OrangeHRM employee form submission
  A new employee receives a generated name in each submitted scenario.

  @employee-journey
  Scenario: Sign in, submit an employee form and open the new personal details
    Given I am signed in to OrangeHRM for employee creation
    When I open the OrangeHRM Add Employee form
    Then the OrangeHRM Add Employee form should be ready
    When I enter a generated employee name
    And I submit the OrangeHRM employee form
    Then the generated employee personal details should open

  @employee-form
  Scenario: Add Employee form opens for the authenticated user
    Given I am signed in to OrangeHRM for employee creation
    When I open the OrangeHRM Add Employee form
    Then the OrangeHRM Add Employee form should be ready

  @employee-submit
  Scenario: Submitting a generated employee opens the new personal details
    Given I am signed in to OrangeHRM for employee creation
    When I open the OrangeHRM Add Employee form
    And I enter a generated employee name
    And I submit the OrangeHRM employee form
    Then the generated employee personal details should open
