@ui @smoke @petclinic
Feature: Spring PetClinic baseline availability
  The browser must reach the PetClinic welcome page before deeper flows run.

  Scenario: PetClinic baseline is ready
    Given the SPRING_PET_CLINIC application is selected
    When I open the selected baseline application
    Then the selected baseline should be ready
