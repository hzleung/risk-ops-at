# risk-ops-at

E2E automation test framework for the Risk Ops Platform: Java 21 + JUnit 6 + Cucumber BDD + Playwright + REST Assured + Allure.

## Run locally

Prerequisites: Risk Ops running (host 4200, cases-remote 4201, API 3333), JDK 21.

```powershell
# Smoke
.\mvnw.cmd -pl test-suites -am verify "-Dcucumber.filter.tags=@smoke and not @wip and not @quarantine"

# Full regression
.\mvnw.cmd -pl test-suites -am clean verify "-Dcucumber.filter.tags=@regression and not @wip and not @quarantine"

# Allure report
.\mvnw.cmd -pl test-suites allure:report
```

## Rules

- Test data preparation priority: API > DB > UI. Regular scenarios isolate data with unique business keys instead of cleanup.
- Shared-resource operations such as `POST /api/__reset`, global config changes, and batch jobs must be tagged `@isolated`.
- Parallelism has a single owner: Cucumber/JUnit Platform scenario-level parallelism. Failsafe stays at `forkCount=1`; never multiply the two.
- Browsers are pre-installed during environment setup; runtime downloads are disabled via `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1`.
- Tags: `@smoke` merge gate, `@regression` full suite, `@api`/`@ui`/`@db` layer, `@e2e` cross-layer, `@wip`/`@quarantine` excluded by default.
