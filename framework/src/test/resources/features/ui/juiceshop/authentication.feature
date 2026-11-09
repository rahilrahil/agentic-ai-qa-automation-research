@ui @smoke @authentication @basic-flow @juiceshop
Feature: Juice Shop authentication and basic flow
  Credentials are supplied through environment variables and never stored in this feature.

  Scenario: Juice Shop user can log in, search products and log out
    Given the JUICE_SHOP application is selected
    When I open the selected baseline application
    And I sign in to the selected application
    Then the authenticated session should be ready
    When I perform the selected application basic flow
    Then the selected application basic flow should succeed
    When I sign out of the selected application
    Then the logged-out session should be ready
