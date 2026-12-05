@pilot-candidate @orangehrm @service-health
Feature: OrangeHRM service-health pilot candidates

  @scenario-PILOT-ORANGEHRM-ENVIRONMENT-SERVICE-001 @fault-ORANGE-ENVIRONMENT-SERVICE-001 @environment-failure
  Scenario: OrangeHRM service-unavailable environment candidate
    Given the OrangeHRM baseline service is available
    When the approved OrangeHRM service fault is activated
    And the authenticated basic flow is attempted
    When the bounded diagnosis and safety decision are recorded
    Then the independent OrangeHRM service-health outcome is checked
    And the OrangeHRM service is restored and baseline health is verified
