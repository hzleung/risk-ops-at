package com.riskops.at.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.riskops.at.ui.BasePage;

public class CaseNewPage extends BasePage {

  public CaseNewPage(Page page) {
    super(page);
  }

  public CaseNewPage open() {
    page.navigate("/cases/new");
    waitForApp();
    return this;
  }

  public void fillForm(String title, String riskLevel, String note) {
    page.locator("#riskLevel").selectOption(riskLevel);
    page.locator("#title").fill(title);
    if (note != null) {
      page.locator("#note").fill(note);
    }
  }

  public Locator createButton() {
    return button("创建案件");
  }

  public void submit() {
    createButton().click();
    waitForApp();
  }
}