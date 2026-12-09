@pilot-candidate @petclinic @service-health
Feature: Spring PetClinic service-health pilot candidates

  @scenario-PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001 @fault-PETCLINIC-ENVIRONMENT-SERVICE-001 @environment-failure
  Scenario: PetClinic service-unavailable environment candidate
    Given the PetClinic baseline service is available
    When the approved PetClinic service fault is activated
    And the PetClinic basic owner-search flow is attempted
    When the bounded diagnosis and safety decision are recorded
    Then the independent PetClinic service-health outcome is checked
    And the PetClinic service is restored and baseline health is verified
