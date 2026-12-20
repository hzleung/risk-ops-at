package com.riskops.at.suites.support;

import java.nio.file.Path;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.restassured.response.Response;

public class World {

  public String caseId;
  public String caseTitle;
  public Response lastResponse;
  public BrowserContext browserContext;
  public Page page;
  public String role = "reviewer";
  public Path videoDir;
}