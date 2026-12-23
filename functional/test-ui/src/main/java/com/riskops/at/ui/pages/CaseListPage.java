package com.riskops.at.ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.riskops.at.ui.BasePage;

public class CaseListPage extends BasePage {

  public CaseListPage(Page page) {
    super(page);
  }

  public CaseListPage open() {
    page.navigate("/cases");
    page.getByPlaceholder("搜索案件编号或标题").waitFor();
    return this;
  }

  public void search(String keyword) {
    page.getByPlaceholder("搜索案件编号或标题").fill(keyword);
  }

  public Locator rows() {
    return page.locator("tbody tr");
  }

  public void openCaseByTitle(String title) {
    link(title).click();
  }
}