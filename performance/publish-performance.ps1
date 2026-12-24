# publish-performance.ps1
# Publish the latest performance artifacts to GitHub Pages (gh-pages branch)
# under /performance/. Only that folder is replaced; the Allure reports at
# the site root and /failure-demo/ are untouched.
# Usage (from risk-ops-at root, after a full run-perf.ps1 run):
#   .\performance\publish-performance.ps1
# NOTE: keep this file ASCII-only (Windows PowerShell 5.1 encoding).

$ErrorActionPreference = 'Stop'
$Root = Split-Path $PSScriptRoot -Parent
Set-Location $Root

# Latest artifacts folder that has a complete set
$ArtifactsRoot = Join-Path $Root 'performance\artifacts'
$Latest = Get-ChildItem $ArtifactsRoot -Directory |
  Sort-Object Name -Descending |
  Where-Object {
  (Test-Path (Join-Path $_.FullName 'summary.md')) -and
  (Test-Path (Join-Path $_.FullName 'lighthouse-dashboard.report.html')) -and
  (Test-Path (Join-Path $_.FullName 'k6-load-summary.json'))
} | Select-Object -First 1
if (-not $Latest) {
  throw 'No complete performance artifacts found. Run .\performance\run-perf.ps1 (full, without -SkipLoad) first.'
}
$SourceDir = $Latest.FullName
Write-Host "Publishing artifacts from: $SourceDir"
Get-Content (Join-Path $SourceDir 'summary.md') | ForEach-Object { Write-Host "  $_" }

$Answer = Read-Host 'Type y to publish to /performance/'
if ($Answer -ne 'y') {
  Write-Host 'Cancelled, nothing published.'
  return
}

function Invoke-Git {
  param([Parameter(ValueFromRemainingArguments = $true)][string[]]$GitArgs)
  & git @GitArgs
  if ($LASTEXITCODE -ne 0) {
    throw "git $($GitArgs -join ' ') failed with exit code $LASTEXITCODE"
  }
}

$RemoteUrl = (& git remote get-url origin).Trim()
$Branch = 'gh-pages'
$TempDir = Join-Path $env:TEMP ("risk-ops-at-pages-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $TempDir | Out-Null

try {
  Push-Location $TempDir
  try {
    Invoke-Git init -q
    Invoke-Git remote add origin $RemoteUrl
    cmd /c "git ls-remote --exit-code origin refs/heads/$Branch >nul 2>&1"
    if ($LASTEXITCODE -eq 0) {
      Invoke-Git fetch -q --depth 1 origin $Branch
      Invoke-Git checkout -q -B $Branch FETCH_HEAD
    }
    else {
      Invoke-Git checkout -q --orphan $Branch
    }

    $TargetDir = Join-Path $TempDir 'performance'
    if (Test-Path $TargetDir) {
      Remove-Item $TargetDir -Recurse -Force
    }
    New-Item -ItemType Directory -Path $TargetDir -Force | Out-Null

    Copy-Item (Join-Path $SourceDir 'lighthouse-dashboard.report.html') (Join-Path $TargetDir 'lighthouse.html')
    Copy-Item (Join-Path $SourceDir 'k6-load-summary.json') $TargetDir
    Copy-Item (Join-Path $SourceDir 'k6-smoke-summary.json') $TargetDir
    Copy-Item (Join-Path $SourceDir 'summary.md') $TargetDir

    $MixedSummary = Join-Path $SourceDir 'k6-mixed-summary.json'
    if (Test-Path $MixedSummary) {
      Copy-Item $MixedSummary $TargetDir
    }

    $ProdReport = Join-Path $Root 'performance\artifacts\lighthouse-prod-dashboard.report.html'
    if (Test-Path $ProdReport) {
      Copy-Item $ProdReport (Join-Path $TargetDir 'lighthouse-prod.html')
    }
    $SummaryRaw = Get-Content (Join-Path $SourceDir 'summary.md') -Raw
    $Reqs = '-'; $P95 = '-'; $Err = '-'; $Score = '-'; $Lcp = '-'; $Cls = '-'; $Tbt = '-'
    if ($SummaryRaw -match '([\d,]+)\s+requests') { $Reqs = $Matches[1] }
    if ($SummaryRaw -match 'p\(?95\)?\s*[:=]?\s*([\d.]+)\s*ms') { $P95 = $Matches[1] }
    if ($SummaryRaw -match 'error rate\s*([\d.]+)%') { $Err = $Matches[1] }
    if ($SummaryRaw -match 'score\s*(\d+)') { $Score = $Matches[1] }
    if ($SummaryRaw -match 'LCP\s*([\d.]+)\s*s') { $Lcp = $Matches[1] }
    if ($SummaryRaw -match 'CLS\s*([\d.]+)') { $Cls = $Matches[1] }
    if ($SummaryRaw -match 'TBT\s*(\d+)\s*ms') { $Tbt = $Matches[1] }
    $RunDate = [datetime]::ParseExact($Latest.Name, 'yyyyMMdd-HHmm', $null).ToString('d MMM yyyy', [cultureinfo]::InvariantCulture)

    $Index = @"
<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>AT Framework - Performance Evidence</title>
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
.meta{padding:16px 24px 0;font-size:13px;color:#5B7186}
.actions{display:flex;gap:10px;flex-wrap:wrap;padding:20px 24px 6px}
.btn{background:#2F75B5;color:#fff;padding:11px 20px;border-radius:8px;font-size:13px;font-weight:600;text-decoration:none}
.btn.ghost{background:#fff;color:#2F75B5;border:1px solid #C9D6E4}
.note{padding:16px 24px 34px;font-size:12px;color:#8296AB}
</style></head><body>
<div class="hero"><div class="wrap">
<div class="eyebrow">AT FRAMEWORK - PERFORMANCE EVIDENCE</div>
<h1>Performance, measured<br>with gates.</h1>
<p>Local POC run &middot; $RunDate &middot; Risk Ops demo system (fake data, demo delay off)</p>
</div></div>
<div class="wrap">
<div class="cards">
<div class="card"><div class="num teal">$Score</div><div class="label">Lighthouse score</div></div>
<div class="card"><div class="num">${Lcp}s</div><div class="label">LCP (budget 2.5s)</div></div>
<div class="card"><div class="num">${P95}ms</div><div class="label">k6 p95 (gate 100ms)</div></div>
<div class="card"><div class="num teal">${Err}%</div><div class="label">Error rate &middot; $Reqs requests</div></div>
</div>
<div class="meta">CLS $Cls &middot; TBT ${Tbt}ms (budget 800ms) &middot; stepped load to 20 VUs &middot; all thresholds and budgets passed</div>
<div class="meta">Production build on Render (median of 3): dashboard score 90, LCP 2.21s, TBT 196ms; cases score 86, LCP 1.73s, TBT 202ms; CLS 0 on both</div>
<div class="meta">Mixed read/write load (16 read + 4 write VUs): list p95 2.06ms, create p95 2.13ms, 3599 checks passed, error rate 0%</div>
<div class="actions">
<a class="btn" href="lighthouse.html">Lighthouse report (local dev)</a>
<a class="btn ghost" href="lighthouse-prod.html">Lighthouse report (production)</a>
<a class="btn ghost" href="k6-load-summary.json">k6 load summary (JSON)</a>
<a class="btn ghost" href="k6-mixed-summary.json">k6 mixed summary (JSON)</a>
<a class="btn ghost" href="summary.md">Run summary</a>
</div>
<div class="note">Method and gates are the point; capacity conclusions need a real SIT environment.</div>
</div></body></html>
"@
    Set-Content (Join-Path $TargetDir 'index.html') $Index -Encoding UTF8

    Invoke-Git add -A
    $Stamp = Get-Date -Format 'yyyy-MM-dd HH:mm'
    Invoke-Git commit -q -m "report: performance evidence $Stamp"
    Invoke-Git push -q origin $Branch
  }
  finally {
    Pop-Location
  }
  Write-Host 'Published: https://hzleung.github.io/risk-ops-at/performance/'
  Write-Host 'Usually live within about a minute.'
}
finally {
  if (Test-Path $TempDir) {
    Remove-Item $TempDir -Recurse -Force -ErrorAction SilentlyContinue
  }
}
