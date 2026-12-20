@api @regression
Feature: Case API and cross-layer flow

  @smoke
  Scenario: Reviewer creates a high-risk case and status is pending review
    Given a reviewer prepares a high-risk case pending review via API
    Then the case status via API should be "pending"

  Scenario: Analyst has no write permission
    When an analyst tries to create a case via API
    Then the API should return status code 403

  Scenario: Closed case cannot transition further
    When transitioning a closed case
    Then the API should return status code 409

  @smoke @ui @e2e
  Scenario: Starting review in the UI syncs the status via API
    Given a reviewer prepares a high-risk case pending review via API
    When the reviewer clicks Start Review on the case detail page
    Then the case status via API should be "reviewing"

  @isolated
  Scenario: Resetting to seed data runs exclusively
    When resetting the case data to the seed state
    Then the seed case total should be 8

  @contract
  Scenario: Case transition response matches the contract
    Given a reviewer prepares a high-risk case pending review via API
    When the reviewer transitions the current case to "reviewing" via API
    Then the latest API response matches the case status contract
