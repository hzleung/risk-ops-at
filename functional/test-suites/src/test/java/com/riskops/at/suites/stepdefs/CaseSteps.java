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

  @Given("a reviewer prepares a high-risk case pending review via API")
  public void prepareHighRiskCase() {
    world.caseTitle = DataFactory.uniqueCaseTitle("High-risk case");
    var response = new CaseApiClient("reviewer")
        .createCase(world.caseTitle, "high", "AT test data note");
    assertThat(response.statusCode()).isEqualTo(201);
    response.then().body(matchesJsonSchemaInClasspath("schemas/case-create-response.json"));
    world.caseId = response.jsonPath().getString("id");
    world.lastResponse = response;
  }

  @When("an analyst tries to create a case via API")
  public void analystCreatesCase() {
    world.lastResponse = new CaseApiClient("analyst")
        .createCase(DataFactory.uniqueCaseTitle("Analyst case"), "low", null);
  }

  @When("transitioning a closed case")
  public void transitionClosedCase() {
    // CASE-003 is a closed seed case; the illegal transition mutates nothing, so it is parallel-safe
    world.lastResponse = new CaseApiClient("reviewer")
        .transitionStatus("CASE-003", "reviewing");
  }

  @When("the reviewer clicks Start Review on the case detail page")
  public void startReviewInUi() {
    CaseListPage list = new CaseListPage(world.page).open();
    list.search(world.caseTitle);
    list.openCaseByTitle(world.caseTitle);
    new CaseDetailPage(world.page).startReview();
  }

  @Then("the case status via API should be {string}")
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

  @Then("the API should return status code {int}")
  public void assertStatusCode(int expected) {
    assertThat(world.lastResponse.statusCode()).isEqualTo(expected);
  }

  @When("resetting the case data to the seed state")
  public void resetCases() {
    world.lastResponse = new CaseApiClient("reviewer").reset();
    assertThat(world.lastResponse.statusCode()).isEqualTo(200);
  }

  @Then("the seed case total should be {int}")
  public void assertSeedTotal(int expected) {
    var response = new CaseApiClient("reviewer").health();
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.jsonPath().getInt("total")).isEqualTo(expected);
  }

  @When("the reviewer transitions the current case to {string} via API")
  public void transitionCurrentCase(String status) {
    world.lastResponse = new CaseApiClient("reviewer")
        .transitionStatus(world.caseId, status);
  }

  @Then("the latest API response matches the case status contract")
  public void assertLatestResponseMatchesCaseStatusContract() {
    assertThat(world.lastResponse.statusCode()).isEqualTo(200);

    world.lastResponse.then().body(
        matchesJsonSchemaInClasspath("schemas/case-status-response.json"));
  }
}