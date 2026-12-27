# risk-ops-at

E2E automation test framework for the Risk Ops Platform: Java 21 + JUnit 6 + Cucumber BDD + Playwright + REST Assured + Allure.

## Repository structure

- `functional/` - functional automation framework (Java 21, JUnit 6, Cucumber BDD, Playwright, REST Assured, JDBC, Allure), five Maven modules: `test-core`, `test-ui`, `test-api`, `test-db`, `test-suites`.
- `performance/` - page performance (Lighthouse) and API load testing (k6).
- `publish-report.ps1` - publishes the functional Allure report to GitHub Pages.
- `Jenkinsfile` - CI pipeline template for the functional suite.

## Prerequisites

- JDK 21
- Risk Ops Platform running locally: host on port 4200, cases-remote on 4201, API on 3333
- Docker running (only needed for the DB demo scenario, which uses Testcontainers PostgreSQL)

## Unified commands

```powershell
# AT smoke suite
.\at.ps1 run -Target at -Env dev -Tags "@smoke and not @wip and not @quarantine"

# PT: K6 and Lighthouse
.\at.ps1 run -Target pt

# Generate local Allure and performance reports
.\at.ps1 report -Target all

# Publish both reports after review
.\at.ps1 publish -Target all
```

Use `-Target at` or `-Target pt` to run, generate, or publish one report set.
Use `-SkipLoad` with `run -Target pt` to skip the longer K6 load scenarios.
AT defaults to `dev` and the smoke tag expression; override with `-Env` and
`-Tags`. `report` never publishes. `publish` checks that the selected report
exists and prompts once before publishing. The AT report is written under
`functional\test-suites\target\site\allure-maven-plugin\`; PT artifacts are
written under `performance\artifacts\<timestamp>\`.

## Run locally with Maven directly

```powershell
cd functional

# Smoke (merge gate)
.\mvnw.cmd -pl test-suites -am verify "-Dcucumber.filter.tags=@smoke and not @wip and not @quarantine"

# Full regression
.\mvnw.cmd -pl test-suites -am clean verify "-Dcucumber.filter.tags=@regression and not @wip and not @quarantine"
```

## View the Allure report locally

Generate the static report, then either open it via a local HTTP server or use the Maven plugin's built-in server:

```powershell
cd functional

# Option A: generate static report files
.\mvnw.cmd -pl test-suites allure:report
# Output: functional\test-suites\target\site\allure-maven-plugin\index.html
# Serve that folder over HTTP (opening index.html via file:// will not load data).

# Option B: generate and serve in one step (opens the report in your browser)
.\mvnw.cmd -pl test-suites allure:serve
```

## Publish the report to GitHub Pages

The report is hosted as a static site so stakeholders can open it from a fixed link:

- Main report: https://hzleung.github.io/risk-ops-at/
- Failure-evidence demo: https://hzleung.github.io/risk-ops-at/failure-demo/

Publishing pushes the generated report to the `gh-pages` branch (report files only; `main` stays clean). The `publish-report.ps1` script in the project root does this with safety checks: it stops if the report is missing or contains sensitive file names, and asks for confirmation before pushing.

```powershell
# 1. Run the full regression and generate the report (see above), verify the numbers.
# 2. Publish the main report to the site root:
.\publish-report.ps1

# Publish a report to a sub-path instead (e.g. the failure-evidence demo).
# This only replaces that sub-folder; the main report is untouched.
.\publish-report.ps1 -SubPath failure-demo
```

First-time setup (once): after the first publish creates the `gh-pages` branch, open the GitHub repository, go to **Settings -> Pages**, choose **Deploy from a branch**, select branch `gh-pages` and folder `/ (root)`, then save. The site usually goes live within about a minute. Later publishes update the same link; no settings change needed.

Notes:

- Republishing the main report preserves the `failure-demo` sub-folder, and vice versa.
- If PowerShell blocks the script, run `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` first.
- The system under test uses fake data only, so the public report contains no sensitive information. For a real internal system, host the report on internal CI (e.g. Jenkins Allure) instead.

## Rules

- Test data preparation priority: API > DB > UI. Regular scenarios isolate data with unique business keys instead of cleanup.
- Shared-resource operations such as `POST /api/__reset`, global config changes, and batch jobs must be tagged `@isolated`.
- Parallelism has a single owner: Cucumber/JUnit Platform scenario-level parallelism. Failsafe stays at `forkCount=1`; never multiply the two.
- Browsers are pre-installed during environment setup; runtime downloads are disabled via `PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1`.
- Tags: `@smoke` merge gate, `@regression` full suite, `@api`/`@ui`/`@db` layer, `@e2e` cross-layer, `@wip`/`@quarantine` excluded by default.
