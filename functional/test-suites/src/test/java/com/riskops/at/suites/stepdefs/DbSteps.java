package com.riskops.at.suites.stepdefs;

import static org.assertj.core.api.Assertions.assertThat;

import com.riskops.at.core.UniqueKey;
import com.riskops.at.db.clients.CaseDbClient;
import com.riskops.at.suites.support.DemoDatabase;
import io.cucumber.java.After;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class DbSteps {

  private String caseKey;

  private CaseDbClient cases() {
    return DemoDatabase.cases();
  }

  @Given("a unique high-risk case pending review exists in the database")
  public void createDemoCase() {
    caseKey = UniqueKey.next("DB-CASE");
    cases().createDemoCase(caseKey, "High-risk case-" + caseKey, "high");
  }

  @When("the case transitions to reviewing in the database")
  public void transitionDemoCase() {
    cases().transitionDemoCase(caseKey, "reviewing", "START_REVIEW", "reviewer");
  }

  @Then("the database should store the reviewing status")
  public void assertStatusSaved() {
    assertThat(cases().findStatus(caseKey)).contains("reviewing");
  }

  @And("the audit table should record one start-review event")
  public void assertAuditRecorded() {
    assertThat(cases().countAudit(caseKey, "START_REVIEW")).isEqualTo(1L);
  }

  @After("@db")
  public void cleanup() {
    if (caseKey != null) {
      cases().deleteDemoCase(caseKey);
    }
  }
}