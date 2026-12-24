// Generates k6.html from k6 summary JSON files + report.template.html.
// Usage: node performance/k6/generate-report.mjs <artifactsDir> <outputHtml>
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const [dir, out] = process.argv.slice(2);
const templatePath = join(dirname(fileURLToPath(import.meta.url)), 'report.template.html');
const load = JSON.parse(readFileSync(join(dir, 'k6-load-summary.json'), 'utf8')).metrics;
const mixedPath = join(dir, 'k6-mixed-summary.json');
const mixed = existsSync(mixedPath) ? JSON.parse(readFileSync(mixedPath, 'utf8')).metrics : null;

const fmt = (n, d = 2) => Number(n).toFixed(d);
const errRate = (m) => {
  const f = m.http_req_failed;
  return ((f.rate !== undefined ? f.rate : f.value || 0) * 100).toFixed(2);
};

const loadP95 = load.http_req_duration['p(95)'];
const rows = [
  ['GET /api/cases (stepped load to 20 VUs)', loadP95, 100, load.http_reqs.count],
];
if (mixed) {
  rows.push(['GET /api/cases (mixed, 16 read VUs)', mixed['http_req_duration{name:list}']['p(95)'], 100, null]);
  rows.push(['POST /api/cases (mixed, 4 write VUs)', mixed['http_req_duration{name:create}']['p(95)'], 150, null]);
}

const rowHtml = rows.map(([name, p95, gate, reqs]) => `
<div class="row">
  <div class="row-head"><span>${name}</span><strong>p95 ${fmt(p95)} ms</strong></div>
  <div class="track"><div class="fill" style="width:${Math.min(100, (p95 / gate) * 100).toFixed(1)}%"></div></div>
  <div class="row-meta">gate p95 &lt; ${gate} ms${reqs ? ` &middot; ${reqs.toLocaleString('en-US')} requests` : ''} &middot; headroom ${fmt(gate / p95, 0)}x</div>
</div>`).join('');

const html = readFileSync(templatePath, 'utf8')
  .replaceAll('{{LOAD_P95}}', fmt(loadP95))
  .replaceAll('{{LOAD_REQUESTS}}', load.http_reqs.count.toLocaleString('en-US'))
  .replaceAll('{{ERROR_RATE}}', errRate(load))
  .replaceAll('{{MIXED_CHECKS}}', mixed ? mixed.checks.passes.toLocaleString('en-US') : '-')
  .replaceAll('{{ROWS}}', rowHtml);

writeFileSync(out, html);
console.log('k6.html generated');