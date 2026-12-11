@pilot-candidate @orangehrm @employee-list
Feature: OrangeHRM employee-list pilot candidates

  @scenario-PILOT-ORANGEHRM-LOCATOR-EMPLOYEE-LIST-001 @fault-ORANGE-LOCATOR-EMPLOYEE-LIST-001 @locator-drift
  Scenario: OrangeHRM employee-list locator drift candidate
    Given the OrangeHRM baseline is available
    When the approved OrangeHRM employee-list locator variant is activated
    And the authenticated employee-list flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the original assertion is re-run and recorded
    Then the independent employee-list outcome is checked
    And the OrangeHRM baseline is restored and verified

  @scenario-PILOT-ORANGEHRM-REGRESSION-EMPLOYEE-LIST-001 @fault-ORANGE-REGRESSION-EMPLOYEE-LIST-001 @genuine-regression
  Scenario: OrangeHRM employee-list empty-result regression candidate
    Given the OrangeHRM baseline is available
    When the approved OrangeHRM employee-list regression variant is activated
    And the authenticated employee-list flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the independent employee-list outcome is checked
    And the OrangeHRM baseline is restored and verified
