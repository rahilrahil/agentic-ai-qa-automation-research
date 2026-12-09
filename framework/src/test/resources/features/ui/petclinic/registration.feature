@ui @petclinic @registration
Feature: Spring PetClinic owner creation
  PetClinic has no account registration; the equivalent data-entry surface is the
  Add Owner form. Each submission uses a generated last name to avoid seed conflicts.

  @registration-form
  Scenario: Add-owner form is available to a visitor
    Given the PetClinic add-owner form is open
    Then the PetClinic add-owner form should be ready

  @registration-submit
  Scenario: Completed add-owner form saves a new owner
    Given the PetClinic add-owner form is open
    When I submit the completed add-owner form
    Then the new PetClinic owner should be saved
