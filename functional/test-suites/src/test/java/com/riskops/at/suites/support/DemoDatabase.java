package com.riskops.at.suites.support;

import com.riskops.at.db.DbClient;
import com.riskops.at.db.DbSettings;
import com.riskops.at.db.clients.CaseDbClient;
import org.testcontainers.containers.PostgreSQLContainer;

public final class DemoDatabase {

  private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
      .withDatabaseName("riskops_at")
      .withUsername("at_user")
      .withPassword("at_password");

  private static CaseDbClient cases;

  private DemoDatabase() {
  }

  public static synchronized CaseDbClient cases() {
    if (cases == null) {
      POSTGRES.start();
      DbClient db = new DbClient(new DbSettings(
          POSTGRES.getJdbcUrl(),
          POSTGRES.getUsername(),
          POSTGRES.getPassword()));
      initSchema(db);
      cases = new CaseDbClient(db);
    }
    return cases;
  }

  private static void initSchema(DbClient db) {
    db.execute("""
        CREATE TABLE IF NOT EXISTS demo_case (
            case_key VARCHAR(80) PRIMARY KEY,
            title VARCHAR(200) NOT NULL,
            status VARCHAR(30) NOT NULL,
            risk_level VARCHAR(20) NOT NULL,
            created_at TIMESTAMPTZ NOT NULL DEFAULT now()
        )
        """);
    db.execute("""
        CREATE TABLE IF NOT EXISTS demo_case_audit (
            id BIGSERIAL PRIMARY KEY,
            case_key VARCHAR(80) NOT NULL REFERENCES demo_case(case_key) ON DELETE CASCADE,
            action VARCHAR(50) NOT NULL,
            actor VARCHAR(50) NOT NULL,
            created_at TIMESTAMPTZ NOT NULL DEFAULT now()
        )
        """);
  }
}