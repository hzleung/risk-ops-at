package com.riskops.at.db;

import com.riskops.at.core.TestConfig;

public record DbSettings(String jdbcUrl, String username, String password) {

  /** Real environments read config/env vars; the password never enters the repo, CI injects DB_PASSWORD. */
  public static DbSettings fromConfig() {
    return new DbSettings(
        TestConfig.require("db.url"),
        TestConfig.require("db.username"),
        TestConfig.get("db.password", ""));
  }
}