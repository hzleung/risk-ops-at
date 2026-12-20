@regression
Feature: Case persistence and audit verification (DB demo)

  @db @technical
  Scenario: Case status transition is persisted with an audit record
    Given a unique high-risk case pending review exists in the database
    When the case transitions to reviewing in the database
    Then the database should store the reviewing status
    And the audit table should record one start-review event
