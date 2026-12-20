package com.riskops.at.db;

import com.riskops.at.core.TestConfig;

public record DbSettings(String jdbcUrl, String username, String password) {

  /** 真实环境从配置/环境变量读；密码不进仓库，CI 用 DB_PASSWORD 注入。 */
  public static DbSettings fromConfig() {
    return new DbSettings(
        TestConfig.require("db.url"),
        TestConfig.require("db.username"),
        TestConfig.get("db.password", ""));
  }
}