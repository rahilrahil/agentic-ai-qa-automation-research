@pilot-candidate @petclinic @owner-search
Feature: Spring PetClinic owner-search pilot candidates

  @scenario-PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001 @fault-PETCLINIC-LOCATOR-OWNER-SEARCH-001 @locator-drift
  Scenario: PetClinic owner-search locator drift candidate
    Given the PetClinic baseline is available
    When the approved PetClinic owner-search locator variant is activated
    And the PetClinic owner-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the original assertion is re-run and recorded
    Then the independent PetClinic owner-search outcome is checked
    And the PetClinic baseline is restored and verified

  @scenario-PILOT-PETCLINIC-TIMING-OWNER-SEARCH-001 @fault-PETCLINIC-TIMING-OWNER-SEARCH-001 @timing
  Scenario: PetClinic owner-search timing candidate
    Given the PetClinic baseline is available
    When the approved PetClinic owner-search timing variant is activated
    And the PetClinic owner-search timing flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the original assertion is re-run and recorded
    Then the independent PetClinic owner-search outcome is checked
    And the PetClinic baseline is restored and verified

  @scenario-PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001 @fault-PETCLINIC-REGRESSION-OWNER-SEARCH-001 @genuine-regression
  Scenario: PetClinic owner-list empty-result regression candidate
    Given the PetClinic baseline is available
    When the approved PetClinic owner-list empty-result regression variant is activated
    And the PetClinic owner-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the independent PetClinic owner-search outcome is checked
    And the PetClinic baseline is restored and verified

  @scenario-PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-002 @fault-PETCLINIC-REGRESSION-OWNER-SEARCH-002 @genuine-regression
  Scenario: PetClinic Davis-search incorrect-result regression candidate
    Given the PetClinic baseline is available
    When the approved PetClinic Davis-search regression variant is activated
    And the PetClinic Davis-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the independent PetClinic Davis-search outcome is checked
    And the PetClinic baseline is restored and verified
