@pilot-candidate @orangehrm @login-readiness
Feature: OrangeHRM login-readiness pilot candidates

  @scenario-PILOT-ORANGEHRM-TIMING-LOGIN-001 @fault-ORANGE-TIMING-LOGIN-001 @timing
  Scenario: OrangeHRM login readiness timing candidate
    Given the OrangeHRM baseline is available
    When the approved OrangeHRM login timing variant is activated
    And the OrangeHRM login flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the original assertion is re-run and recorded
    Then the independent login-readiness outcome is checked
    And the OrangeHRM baseline is restored and verified
