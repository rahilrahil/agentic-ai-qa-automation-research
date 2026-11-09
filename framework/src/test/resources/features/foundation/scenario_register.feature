@foundation
Feature: Framework foundation validation
  The development register must be valid before any research scenario can be planned.

  Scenario: Validate the development-only scenario register
    Given framework configuration is loaded
    When the development scenario register is validated
    Then the register has no validation errors

