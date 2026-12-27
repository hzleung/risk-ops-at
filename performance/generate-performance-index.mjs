import { copyFileSync, existsSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const [runDir, hostedJsonPath, hostedHtmlPath] = process.argv.slice(2);
if (!runDir) {
  throw new Error('Usage: node performance/generate-performance-index.mjs <runDir> [hostedJson] [hostedHtml]');
}

const readJson = (path) => (existsSync(path) ? JSON.parse(readFileSync(path, 'utf8')) : null);
const formatUtc = (value) => value
  ? new Date(value).toISOString().replace('T', ' ').replace(/\.\d{3}Z$/, ' UTC')
  : 'not recorded';
const localK6 = readJson(join(runDir, 'k6-load-summary.json'));
const mixedK6 = readJson(join(runDir, 'k6-mixed-summary.json'));
const localLighthouse = readJson(join(runDir, 'lighthouse-dashboard.report.json'));
const hostedLighthouse = hostedJsonPath ? readJson(hostedJsonPath) : null;
const summary = readFileSync(join(runDir, 'summary.md'), 'utf8');
const runId = runDir.split(/[\\/]/).filter(Boolean).at(-1);
const env = summary.match(/^Environment:\s*(.+)$/m)?.[1] ?? 'Environment not recorded';
const runDate = runId.match(/^(\d{4})(\d{2})(\d{2})-/)
  ? `${runId.slice(6, 8)} ${new Date(Date.UTC(Number(runId.slice(0, 4)), Number(runId.slice(4, 6)) - 1)).toLocaleString('en', { month: 'short', timeZone: 'UTC' })} ${runId.slice(0, 4)}`
  : 'Date not recorded';

const metric = (report, key) => report?.metrics?.[key];
const reqCount = metric(localK6, 'http_reqs')?.count ?? '—';
const p95 = metric(localK6, 'http_req_duration')?.['p(95)'];
const errRate = metric(localK6, 'http_req_failed')?.value;
const listP95 = metric(mixedK6, 'http_req_duration{name:list}')?.['p(95)'];
const createP95 = metric(mixedK6, 'http_req_duration{name:create}')?.['p(95)'];
const mixedErrRate = metric(mixedK6, 'http_req_failed')?.value;
const checks = metric(mixedK6, 'checks')?.passes ?? '—';
const vus = metric(localK6, 'vus_max')?.value ?? '—';
const localScore = localLighthouse ? Math.round(localLighthouse.categories.performance.score * 100) : '—';
const localLcp = localLighthouse ? localLighthouse.audits['largest-contentful-paint'].numericValue / 1000 : '—';
const localCls = localLighthouse ? localLighthouse.audits['cumulative-layout-shift'].numericValue : '—';
const localTbt = localLighthouse ? Math.round(localLighthouse.audits['total-blocking-time'].numericValue) : '—';
const hostedScore = hostedLighthouse ? Math.round(hostedLighthouse.categories.performance.score * 100) : '—';
const hostedLcp = hostedLighthouse ? (hostedLighthouse.audits['largest-contentful-paint'].numericValue / 1000).toFixed(2) : '—';
const hostedCls = hostedLighthouse ? hostedLighthouse.audits['cumulative-layout-shift'].numericValue.toFixed(3) : '—';
const hostedTbt = hostedLighthouse ? Math.round(hostedLighthouse.audits['total-blocking-time'].numericValue) : '—';
const gateStatus = summary.includes('All thresholds and budgets passed.')
  ? 'passed'
  : summary.match(/^FAILED:.*$/m)?.[0] ?? 'not reported';

const performanceSummary = {
  runId,
  environment: env,
  runDate,
  gateStatus,
  local: {
    k6Load: localK6 ? { requests: reqCount, p95Ms: p95, errorRate: errRate, maxVus: vus } : null,
    k6Mixed: mixedK6 ? { listP95Ms: listP95, createP95Ms: createP95, errorRate: mixedErrRate, checksPassed: checks } : null,
    lighthouse: localLighthouse ? {
      url: localLighthouse.finalDisplayedUrl,
      fetchedAt: localLighthouse.fetchTime,
      score: localScore,
      lcpMs: Math.round(localLighthouse.audits['largest-contentful-paint'].numericValue),
      cls: localCls,
      tbtMs: localTbt,
    } : null,
  },
  hostedLighthouse: hostedLighthouse ? {
    url: hostedLighthouse.finalDisplayedUrl,
    fetchedAt: hostedLighthouse.fetchTime,
    score: hostedScore,
    lcpMs: Math.round(hostedLighthouse.audits['largest-contentful-paint'].numericValue),
    cls: hostedLighthouse ? Number(hostedCls) : '—',
    tbtMs: hostedTbt,
  } : null,
};

writeFileSync(join(runDir, 'performance-summary.json'), `${JSON.stringify(performanceSummary, null, 2)}\n`);
const localHtmlPath = join(runDir, 'lighthouse-dashboard.report.html');
if (existsSync(localHtmlPath)) copyFileSync(localHtmlPath, join(runDir, 'lighthouse.html'));
if (hostedJsonPath && hostedLighthouse) {
  copyFileSync(hostedJsonPath, join(runDir, 'lighthouse-hosted.json'));
}
if (hostedHtmlPath && existsSync(hostedHtmlPath)) {
  copyFileSync(hostedHtmlPath, join(runDir, 'lighthouse-hosted.html'));
}

const templatePath = new URL('./performance-index.template.html', import.meta.url);
let html = readFileSync(templatePath, 'utf8');
const values = {
  RUN_ID: runId,
  RUN_DATE: runDate,
  ENVIRONMENT: env,
  LOCAL_SCORE: localScore,
  LCP: typeof localLcp === 'number' ? localLcp.toFixed(2) : localLcp,
  P95: typeof p95 === 'number' ? p95.toFixed(2) : '—',
  ERR: typeof errRate === 'number' ? (errRate * 100).toFixed(2) : '—',
  REQS: reqCount,
  CLS: typeof localCls === 'number' ? localCls.toFixed(3) : localCls,
  TBT: localTbt,
  VUS: vus,
  GATE_STATUS: gateStatus,
  MIXED_LIST: typeof listP95 === 'number' ? listP95.toFixed(2) : '—',
  MIXED_CREATE: typeof createP95 === 'number' ? createP95.toFixed(2) : '—',
  MIXED_CHECKS: checks,
  MIXED_ERR: typeof mixedErrRate === 'number' ? (mixedErrRate * 100).toFixed(2) : '—',
  LOCAL_FETCHED_AT: formatUtc(localLighthouse?.fetchTime),
  HOSTED_SCORE: hostedScore,
  HOSTED_LCP: hostedLcp,
  HOSTED_CLS: hostedCls,
  HOSTED_TBT: hostedTbt,
  HOSTED_FETCHED_AT: hostedLighthouse ? formatUtc(hostedLighthouse.fetchTime) : 'not included',
  HOSTED_REPORT_LINK: hostedLighthouse && hostedHtmlPath && existsSync(hostedHtmlPath)
    ? 'lighthouse-hosted.html'
    : '#hosted-report-not-included',
};
for (const [key, value] of Object.entries(values)) {
  html = html.replaceAll(`{{${key}}}`, String(value));
}
writeFileSync(join(runDir, 'index.html'), html);
console.log(`Performance index generated: ${join(runDir, 'index.html')}`);
