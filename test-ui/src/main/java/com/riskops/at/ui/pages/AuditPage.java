package com.riskops.at.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.riskops.at.ui.BasePage;

public class AuditPage extends BasePage {

  public AuditPage(Page page) {
    super(page);
  }

  public AuditPage open() {
    page.navigate("/audit");
    heading().waitFor();
    return this;
  }

  public Locator heading() {
    return heading("审计日志");
  }

  public Locator rows() {
    return page.locator("tbody tr");
  }
}