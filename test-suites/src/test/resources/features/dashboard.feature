@ui @regression
Feature: Dashboard

  @smoke
  Scenario: Dashboard shows the pending summary
    When opening the dashboard
    Then the pending summary should be visible
