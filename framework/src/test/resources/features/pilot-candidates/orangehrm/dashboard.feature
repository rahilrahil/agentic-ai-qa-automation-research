@pilot-candidate @orangehrm @dashboard
Feature: OrangeHRM dashboard pilot candidates

  @scenario-PILOT-ORANGEHRM-REGRESSION-DASHBOARD-001 @fault-ORANGE-REGRESSION-DASHBOARD-001 @genuine-regression
  Scenario: OrangeHRM dashboard incorrect-summary regression candidate
    Given the OrangeHRM baseline dashboard flow is available
    When the approved OrangeHRM dashboard regression variant is activated
    And the authenticated dashboard flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the independent dashboard outcome is checked
    And the OrangeHRM baseline is restored and verified
