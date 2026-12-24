// Generates k6.html from k6 summary JSON files in a run artifacts folder.
// Usage: node performance/generate-k6-report.mjs <artifactsDir> <outputHtml>
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const [dir, out] = process.argv.slice(2);
const load = JSON.parse(readFileSync(join(dir, 'k6-load-summary.json'), 'utf8')).metrics;
const mixedPath = join(dir, 'k6-mixed-summary.json');
const mixed = existsSync(mixedPath) ? JSON.parse(readFileSync(mixedPath, 'utf8')).metrics : null;

const fmt = (n, d = 2) => Number(n).toFixed(d);
const errRate = (m) => {
  const f = m.http_req_failed;
  return ((f.rate !== undefined ? f.rate : f.value || 0) * 100).toFixed(2);
};
const bar = (value, gate) => Math.min(100, (value / gate) * 100).toFixed(1);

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
  <div class="track"><div class="fill" style="width:${bar(p95, gate)}%"></div></div>
  <div class="row-meta">gate p95 &lt; ${gate} ms${reqs ? ` &middot; ${reqs.toLocaleString('en-US')} requests` : ''} &middot; headroom ${fmt(gate / p95, 0)}x</div>
</div>`).join('');

const html = `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>AT Framework - k6 Results</title>
<style>
*{box-sizing:border-box}body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:#F3F6FA;color:#10243B}
.hero{background:#10243B;color:#fff;padding:44px 24px 36px}
.wrap{max-width:880px;margin:auto}
.eyebrow{font-size:11px;letter-spacing:2px;color:#7FB3D9}
h1{margin:10px 0 8px;font-size:34px;line-height:1.15}
.hero p{margin:0;color:#B9CBDD;font-size:14px}
.cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:14px;padding:26px 24px 6px}
.card{background:#fff;border-radius:12px;padding:20px;box-shadow:0 1px 4px rgba(16,36,59,.06)}
.num{font-size:34px;font-weight:700}
.teal{color:#168C8C}
.label{font-size:12px;color:#5B7186;margin-top:4px}
.panel{background:#fff;border-radius:12px;margin:20px 24px 6px;padding:22px;box-shadow:0 1px 4px rgba(16,36,59,.06)}
.panel h2{margin:0 0 16px;font-size:16px}
.row{margin-bottom:18px}
.row-head{display:flex;justify-content:space-between;font-size:13px;margin-bottom:6px}
.track{background:#E4ECF4;border-radius:6px;height:10px;overflow:hidden}
.fill{background:#168C8C;height:100%;border-radius:6px}
.row-meta{font-size:12px;color:#8296AB;margin-top:5px}
.note{padding:16px 24px 34px;font-size:12px;color:#8296AB}
a{color:#2F75B5}
</style></head><body>
<div class="hero"><div class="wrap">
<div class="eyebrow">AT FRAMEWORK - K6 RESULTS</div>
<h1>API load, per endpoint.</h1>
<p>Local POC run &middot; Risk Ops demo system (fake data, demo delay off)</p>
</div></div>
<div class="wrap">
<div class="cards">
<div class="card"><div class="num">${fmt(loadP95)}ms</div><div class="label">Load p95 (gate 100ms)</div></div>
<div class="card"><div class="num">${load.http_reqs.count.toLocaleString('en-US')}</div><div class="label">Load requests</div></div>
<div class="card"><div class="num teal">${errRate(load)}%</div><div class="label">Error rate</div></div>
<div class="card"><div class="num teal">${mixed ? mixed.checks.passes.toLocaleString('en-US') : '-'}</div><div class="label">Mixed checks passed</div></div>
</div>
<div class="panel"><h2>p95 latency vs gate</h2>${rowHtml}</div>
<div class="note">Bars show p95 as a share of its gate; shorter is more headroom. Raw data: <a href="k6-load-summary.json">load JSON</a>${mixed ? ' &middot; <a href="k6-mixed-summary.json">mixed JSON</a>' : ''}. Method and gates are the point; capacity conclusions need a real SIT environment.</div>
</div></body></html>`;

writeFileSync(out, html);
console.log('k6.html generated');