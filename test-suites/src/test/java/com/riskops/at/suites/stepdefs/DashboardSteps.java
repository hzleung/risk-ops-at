package com.riskops.at.suites.stepdefs;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.riskops.at.suites.support.World;
import com.riskops.at.ui.pages.DashboardPage;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class DashboardSteps {
  private final World world;

  public DashboardSteps(World world) {
    this.world = world;
  }

  @When("opening the dashboard")
  public void openDashboard() {
    new DashboardPage(world.page).open();
  }

  @Then("the pending summary should be visible")
  public void assertSummaryVisible() {
    assertThat(new DashboardPage(world.page).summary()).isVisible();
  }
}
