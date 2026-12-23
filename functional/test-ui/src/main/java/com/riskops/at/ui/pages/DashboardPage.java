package com.riskops.at.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.riskops.at.ui.BasePage;

public class DashboardPage extends BasePage {
  public DashboardPage(Page page) {
    super(page);
  }

  public DashboardPage open() {
    page.navigate("/dashboard");
    summary().waitFor();
    return this;
  }

  public Locator summary() {
    return page.getByText("待处理", new Page.GetByTextOptions().setExact(false)).first();
  }

  public void switchRole(String role) {
    page.locator("header select").selectOption(role);
  }

  public Locator auditLink() {
    return link(("审计日志"));
  }
}
