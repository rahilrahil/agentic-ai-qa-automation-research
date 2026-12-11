@pilot-candidate @juice-shop @service-health
Feature: Juice Shop service-health pilot candidates

  @scenario-PILOT-JUICESHOP-ENVIRONMENT-SERVICE-001 @fault-JUICE-ENVIRONMENT-SERVICE-001 @environment-failure
  Scenario: Juice Shop service-unavailable environment candidate
    Given the Juice Shop baseline service is available
    When the approved Juice Shop service fault is activated
    And the authenticated basic flow is attempted
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the independent Juice Shop service-health outcome is checked
    And the Juice Shop service is restored and baseline health is verified
