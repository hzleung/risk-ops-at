package com.riskops.at.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.riskops.at.ui.BasePage;

public class CaseDetailPage extends BasePage {

  public CaseDetailPage(Page page) {
    super(page);
  }

  public CaseDetailPage open(String caseId) {
    page.navigate("/cases/" + caseId);
    waitForApp();
    return this;
  }

  public Locator heading() {
    return page.getByRole(com.microsoft.playwright.options.AriaRole.HEADING).first();
  }

  public void startReview() {
    button("开始复核").click();
    waitForApp();
  }

  public void closeCase() {
    button("关闭案件").click();
    waitForApp();
  }
}