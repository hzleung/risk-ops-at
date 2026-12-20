package com.riskops.at.suites.stepdefs;

import com.riskops.at.api.clients.CaseApiClient;
import com.riskops.at.core.DataFactory;
import com.riskops.at.suites.support.World;
import com.riskops.at.ui.pages.CaseDetailPage;
import com.riskops.at.ui.pages.CaseListPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import static org.awaitility.Awaitility.await;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public class CaseSteps {

  private final World world;

  public CaseSteps(World world) {
    this.world = world;
  }

  @Given("审核员通过接口准备一笔待复核的高风险案件")
  public void prepareHighRiskCase() {
    world.caseTitle = DataFactory.uniqueCaseTitle("高风险案件");
    var response = new CaseApiClient("reviewer")
        .createCase(world.caseTitle, "high", "AT 造数备注");
    assertThat(response.statusCode()).isEqualTo(201);
    response.then().body(matchesJsonSchemaInClasspath("schemas/case-create-response.json"));
    world.caseId = response.jsonPath().getString("id");
    world.lastResponse = response;
  }

  @When("分析员尝试通过接口创建案件")
  public void analystCreatesCase() {
    world.lastResponse = new CaseApiClient("analyst")
        .createCase(DataFactory.uniqueCaseTitle("分析员案件"), "low", null);
  }

  @When("对已关闭案件发起状态流转")
  public void transitionClosedCase() {
    // CASE-003 是种子里已关闭的案件，非法流转不改数据，并行安全
    world.lastResponse = new CaseApiClient("reviewer")
        .transitionStatus("CASE-003", "reviewing");
  }

  @When("审核员在案件详情页点击开始复核")
  public void startReviewInUi() {
    CaseListPage list = new CaseListPage(world.page).open();
    list.search(world.caseTitle);
    list.openCaseByTitle(world.caseTitle);
    new CaseDetailPage(world.page).startReview();
  }

  @Then("接口查询案件状态应为 {string}")
  public void assertCaseStatus(String expected) {
    await()
        .atMost(Duration.ofSeconds(10))
        .pollInterval(Duration.ofMillis(250))
        .untilAsserted(() -> {
          var response = new CaseApiClient("reviewer").getCase(world.caseId);
          assertThat(response.statusCode()).isEqualTo(200);
          response.then().body(matchesJsonSchemaInClasspath("schemas/case-detail-response.json"));
          assertThat(response.jsonPath().getString("status")).isEqualTo(expected);
        });
  }

  @Then("接口应返回状态码 {int}")
  public void assertStatusCode(int expected) {
    assertThat(world.lastResponse.statusCode()).isEqualTo(expected);
  }

  @When("重置案件数据到种子状态")
  public void resetCases() {
    world.lastResponse = new CaseApiClient("reviewer").reset();
    assertThat(world.lastResponse.statusCode()).isEqualTo(200);
  }

  @Then("种子案件总数应为 {int}")
  public void assertSeedTotal(int expected) {
    var response = new CaseApiClient("reviewer").health();
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getInt("total")).isEqualTo(expected);
  }

  @When("审核员通过接口将当前案件流转到 {string}")
  public void transitionCurrentCase(String status) {
    world.lastResponse = new CaseApiClient("reviewer")
        .transitionStatus(world.caseId, status);
  }

  @Then("最近一次接口响应符合案件状态契约")
  public void assertLatestResponseMatchesCaseStatusContract() {
    assertThat(world.lastResponse.statusCode()).isEqualTo(200);

    world.lastResponse.then().body(
        matchesJsonSchemaInClasspath("schemas/case-status-response.json"));
  }
}