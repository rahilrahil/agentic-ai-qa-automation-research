@ui @smoke @authentication @basic-flow @orangehrm
Feature: OrangeHRM authentication and basic flow
  Credentials are supplied through environment variables and never stored in this feature.

  Scenario: OrangeHRM user can log in, open the employee list and log out
    Given the ORANGE_HRM application is selected
    When I open the selected baseline application
    And I sign in to the selected application
    Then the authenticated session should be ready
    When I perform the selected application basic flow
    Then the selected application basic flow should succeed
    When I sign out of the selected application
    Then the logged-out session should be ready
