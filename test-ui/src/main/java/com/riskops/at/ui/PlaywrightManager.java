package com.riskops.at.ui;

import java.nio.file.Path;
import java.util.Map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import com.riskops.at.core.TestConfig;

public final class PlaywrightManager {

  private static final ThreadLocal<Playwright> PLAYWRIGHT = new ThreadLocal<>();
  private static final ThreadLocal<Browser> BROWSER = new ThreadLocal<>();

  private PlaywrightManager() {
  }

  public static Browser browser() {
    Browser browser = BROWSER.get();
    if (browser == null) {
      Playwright playwright = Playwright
          .create(new Playwright.CreateOptions().setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
      PLAYWRIGHT.set(playwright);
      BrowserType type = switch (TestConfig.get("ui.browser", "chromium")) {
        case "firefox" -> playwright.firefox();
        case "webkit" -> playwright.webkit();
        default -> playwright.chromium();
      };
      browser = type.launch(new BrowserType.LaunchOptions()
          .setHeadless(TestConfig.getBoolean("ui.headless", true)));
      BROWSER.set(browser);
    }
    return browser;
  }

  public static BrowserContext newContext() {
    return newContext(null);
  }

  public static BrowserContext newContext(Path videoDir) {
    Browser.NewContextOptions options = new Browser.NewContextOptions().setBaseURL(TestConfig.baseUrl());

    if (videoDir != null) {
      options.setRecordVideoDir(videoDir).setRecordVideoSize(1280, 720);
    }
    return browser().newContext(options);
  }

  public static void shutdownThread() {
    Browser browser = BROWSER.get();
    if (browser != null) {
      browser.close();
      BROWSER.remove();
    }
    Playwright playwright = PLAYWRIGHT.get();
    if (playwright != null) {
      playwright.close();
      PLAYWRIGHT.remove();
    }
  }
}