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

  @Given("数据库中有一件唯一的高风险待复核案件")
  public void createDemoCase() {
    caseKey = UniqueKey.next("DB-CASE");
    cases().createDemoCase(caseKey, "高风险案件-" + caseKey, "high");
  }

  @When("该案件在数据库中流转到复核中")
  public void transitionDemoCase() {
    cases().transitionDemoCase(caseKey, "reviewing", "START_REVIEW", "reviewer");
  }

  @Then("数据库应保存复核中状态")
  public void assertStatusSaved() {
    assertThat(cases().findStatus(caseKey)).contains("reviewing");
  }

  @And("审计表应记录一次开始复核")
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