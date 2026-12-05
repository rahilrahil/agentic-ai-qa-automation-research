@pilot @ui @juiceshop @checkout
Feature: Dynamic Juice Shop checkout pilot candidate
  The complete checkout uses generated identity/address data and configured synthetic card data.

  Scenario: Product detail, basket, registration and order completion
    Given I start a new Juice Shop checkout session
    When I search for Apple products
    And I open the Apple Juice product details
    And I add the Apple Juice product to the basket
    And I register a new generated Juice Shop user
    And I sign in with the generated Juice Shop user
    And I complete the authenticated checkout
    Then the dynamic order completion should be confirmed
