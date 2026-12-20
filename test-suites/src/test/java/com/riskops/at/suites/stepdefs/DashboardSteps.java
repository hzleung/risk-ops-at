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

  @When("打开工作台")
  public void openDashboard() {
    new DashboardPage(world.page).open();
  }

  @Then("应看到待处理汇总")
  public void assertSummaryVisible() {
    assertThat(new DashboardPage(world.page).summary()).isVisible();
  }
}
