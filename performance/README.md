# Performance testing

This POC has two independent performance tracks for the Risk Ops demo platform:

- **API load testing with k6**: smoke, stepped-load, and mixed read/write scenarios.
- **Page performance with Lighthouse**: local and hosted dashboard audits with budgets.

From the repository root, run both tracks with `./performance/run-perf.ps1`. Use `-SkipLoad` to
skip the longer k6 load scenarios. Outputs are written under
`performance\artifacts\<timestamp>\`; K6 results include summary JSON and HTML
dashboards, while Lighthouse produces HTML and JSON reports. `at.ps1 report pt`
also generates a local `index.html` and `performance-summary.json` from those
raw results. These reports are separate from the functional AT Allure report.

## Captured POC snapshot

The latest complete local run in this repository is dated 24 Dec 2026:

- Local k6 stepped load: 6,265 requests, p95 0.90 ms, 0% failed requests, up to 20 VUs.
- Local k6 mixed read/write: 3,602 requests, p95 1.61 ms for list and 1.19 ms for create, 0% failed requests.
- Local Lighthouse dashboard: performance score 82, LCP 1.87 s, CLS 0, TBT 673 ms.
- Hosted Lighthouse dashboard: performance score 89, LCP 1.41 s, CLS 0, TBT 225 ms.

K6 and Lighthouse ran against different demo environments. These results show
that the POC scenarios and report pipeline work; they are not production
capacity benchmarks. The generated performance evidence is published separately
from Allure under the Performance section of the AT Framework Portal.
