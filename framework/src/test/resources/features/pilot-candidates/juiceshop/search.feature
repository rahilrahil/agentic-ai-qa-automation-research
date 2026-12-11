@pilot-candidate @juice-shop @search
Feature: Juice Shop product-search pilot candidates

  @scenario-PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001 @fault-JUICE-LOCATOR-SEARCH-APPLE-001 @locator-drift
  Scenario: Juice Shop Apple-search locator drift candidate
    Given the Juice Shop baseline is available
    When the approved Juice Shop Apple-search locator variant is activated
    And the authenticated Apple-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the original assertion is re-run and recorded
    Then the independent Apple-search outcome is checked
    And the Juice Shop baseline is restored and verified

  @scenario-PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001 @fault-JUICE-TIMING-SEARCH-APPLE-001 @timing
  Scenario: Juice Shop Apple-search timing candidate
    Given the Juice Shop baseline is available
    When the approved Juice Shop Apple-search timing variant is activated
    And the authenticated Apple-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the original assertion is re-run and recorded
    Then the independent Apple-search outcome is checked
    And the Juice Shop baseline is restored and verified

  @scenario-PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001 @fault-JUICE-REGRESSION-SEARCH-APPLE-001 @genuine-regression
  Scenario: Juice Shop Apple empty-result regression candidate
    Given the Juice Shop baseline is available
    When the approved Juice Shop Apple-search regression variant is activated
    And the authenticated Apple-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the hidden fault activation is independently validated
    Then the independent Apple-search outcome is checked
    And the Juice Shop baseline is restored and verified

  @scenario-PILOT-JUICESHOP-REGRESSION-SEARCH-BANANA-001 @fault-JUICE-REGRESSION-SEARCH-BANANA-001 @genuine-regression
  Scenario: Juice Shop Banana incorrect-result regression candidate
    Given the Juice Shop baseline is available
    When the approved Juice Shop Banana-search regression variant is activated
    And the authenticated Banana-search flow is executed
    When the bounded diagnosis and safety decision are recorded
    Then the independent Banana-search outcome is checked
    And the Juice Shop baseline is restored and verified
