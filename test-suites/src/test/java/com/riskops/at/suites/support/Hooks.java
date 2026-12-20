package com.riskops.at.suites.support;

import com.microsoft.playwright.Tracing;
import com.riskops.at.core.Attachments;
import com.riskops.at.ui.PlaywrightManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

public class Hooks {

  private final World world;

  public Hooks(World world) {
    this.world = world;
  }

  @Before("@ui")
  public void openBrowser() {
    world.browserContext = PlaywrightManager.newContext();
    world.browserContext.tracing().start(new Tracing.StartOptions()
        .setScreenshots(true).setSnapshots(true));
    world.page = world.browserContext.newPage();
  }

  @After("@ui")
  public void closeBrowser(Scenario scenario) {
    if (world.page != null && scenario.isFailed()) {
      Attachments.bytes("失败截图", "image/png", world.page.screenshot(), ".png");
    }
    if (world.browserContext != null) {
      world.browserContext.tracing().stop();
      world.browserContext.close();
    }
  }
}