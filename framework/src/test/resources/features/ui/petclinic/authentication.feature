@ui @smoke @authentication @basic-flow @petclinic
Feature: Spring PetClinic basic flow
  PetClinic has no authentication; session readiness is confirmed by home page availability.

  Scenario: PetClinic user can access owner search and browse owners
    Given the SPRING_PET_CLINIC application is selected
    When I open the selected baseline application
    And I sign in to the selected application
    Then the authenticated session should be ready
    When I perform the selected application basic flow
    Then the selected application basic flow should succeed
    When I sign out of the selected application
    Then the logged-out session should be ready
