package com.riskops.at.api.clients;

import com.riskops.at.api.ApiClient;

import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

import java.util.HashMap;
import java.util.Map;

public class CaseApiClient extends ApiClient {
  public CaseApiClient(String role) {
    super(role);
  }

  public Response health() {
    return given().spec(spec()).when().get("/health");
  }

  public Response listCases() {
    return given().spec(spec()).when().get("/cases");
  }

  public Response getCase(String id) {
    return given().spec(spec()).pathParam("id", id).when().get("/cases/{id}");
  }

  public Response createCase(String title, String riskLevel, String note) {
    Map<String, Object> body = new HashMap<>();
    body.put("title", title);
    body.put("riskLevel", riskLevel);
    if (note != null) {
      body.put("note", note);
    }
    return given().spec(spec()).body(body).when().post("/cases");
  }

  public Response transitionStatus(String id, String toStatus) {
    return given().spec(spec())
        .pathParam("id", id)
        .body(Map.of("status", toStatus))
        .when().patch("/cases/{id}/status");
  }

  /** Seed reset for @isolated scenarios only; parallel scenarios must never call this, it would clobber their data. */
  public Response reset() {
    return given().spec(spec()).when().post("/__reset");
  }

}
