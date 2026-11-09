@ui @smoke @orangehrm
Feature: OrangeHRM baseline availability
  The browser must reach the OrangeHRM login page before deeper flows run.

  Scenario: OrangeHRM baseline is ready
    Given the ORANGE_HRM application is selected
    When I open the selected baseline application
    Then the selected baseline should be ready
