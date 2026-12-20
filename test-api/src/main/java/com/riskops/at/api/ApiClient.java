package com.riskops.at.api;

import com.riskops.at.core.TestConfig;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

// Shared baseUri and x-user-role header
public abstract class ApiClient {
  protected final String role;

  protected ApiClient(String role) {
    this.role = role;
  }

  protected RequestSpecification spec() {
    RequestSpecBuilder builder = new RequestSpecBuilder()
        .setBaseUri(TestConfig.apiBaseUrl())
        .setContentType(ContentType.JSON)
        .setAccept(ContentType.JSON)
        .log(LogDetail.METHOD)
        .log(LogDetail.URI);
    if (role != null) {
      builder.addHeader("x-user-role", role);
    }
    return builder.build();
  }

  static {
    RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
  }

}
