package com.riskops.at.db.clients;

import com.riskops.at.db.DbClient;
import java.util.Optional;

public final class CaseDbClient {

  private final DbClient db;

  public CaseDbClient(DbClient db) {
    this.db = db;
  }

  public void createDemoCase(String caseKey, String title, String riskLevel) {
    db.updateInTransaction(
        new String[] {
            "INSERT INTO demo_case(case_key, title, status, risk_level) VALUES (?, ?, 'pending', ?)",
            "INSERT INTO demo_case_audit(case_key, action, actor) VALUES (?, 'CREATE', 'at')"
        },
        new Object[][] {
            { caseKey, title, riskLevel },
            { caseKey }
        });
  }

  public void transitionDemoCase(String caseKey, String toStatus, String action, String actor) {
    db.updateInTransaction(
        new String[] {
            "UPDATE demo_case SET status = ? WHERE case_key = ?",
            "INSERT INTO demo_case_audit(case_key, action, actor) VALUES (?, ?, ?)"
        },
        new Object[][] {
            { toStatus, caseKey },
            { caseKey, action, actor }
        });
  }

  public Optional<String> findStatus(String caseKey) {
    return db.queryOne(
        "SELECT status FROM demo_case WHERE case_key = ?",
        rs -> rs.getString(1),
        caseKey);
  }

  public long countAudit(String caseKey, String action) {
    return db.queryLong(
        "SELECT COUNT(*) FROM demo_case_audit WHERE case_key = ? AND action = ?",
        caseKey, action);
  }

  public void deleteDemoCase(String caseKey) {
    db.update("DELETE FROM demo_case WHERE case_key = ?", caseKey);
  }
}