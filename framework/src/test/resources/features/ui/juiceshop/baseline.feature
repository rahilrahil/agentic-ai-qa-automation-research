@ui @smoke @juiceshop
Feature: Juice Shop baseline availability
  The browser must reach the Juice Shop product page before deeper flows run.

  Scenario: Juice Shop baseline is ready
    Given the JUICE_SHOP application is selected
    When I open the selected baseline application
    Then the selected baseline should be ready
