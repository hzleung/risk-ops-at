# run-perf.ps1
# One-click performance run: k6 smoke + k6 load + Lighthouse with budget.
# Prerequisite: Risk Ops running with API_DELAY_MS=0 (demo delay off):
#   $env:API_DELAY_MS="0"; npm run dev:all   (in the risk-ops-platform repo)
# Usage (from risk-ops-at root):
#   .\performance\run-perf.ps1            full run (about 6 minutes)
#   .\performance\run-perf.ps1 -SkipLoad  smoke + Lighthouse only (about 1 minute)
# NOTE: keep this file ASCII-only (Windows PowerShell 5.1 encoding).

param([switch]$SkipLoad)

$ErrorActionPreference = 'Continue'
$Root = Split-Path $PSScriptRoot -Parent
Set-Location $Root

$Stamp = Get-Date -Format 'yyyyMMdd-HHmm'
$OutDir = Join-Path $Root "performance\artifacts\$Stamp"
New-Item -ItemType Directory -Path $OutDir -Force | Out-Null
$Failures = @()

function Test-Endpoint {
  param([string]$Url, [string]$Name)
  try {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $null = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 5
    $sw.Stop()
    Write-Host "[ok] $Name reachable ($([int]$sw.Elapsed.TotalMilliseconds) ms)"
    return $sw.Elapsed.TotalMilliseconds
  } catch {
    throw "$Name not reachable at $Url. Start Risk Ops first (API_DELAY_MS=0)."
  }
}

Write-Host '== Health checks =='
$HealthMs = Test-Endpoint 'http://localhost:3333/api/health' 'API'
$null = Test-Endpoint 'http://localhost:4200' 'Web host'
if ($HealthMs -gt 200) {
  throw "API health took $([int]$HealthMs) ms - demo delay is probably ON. Restart Risk Ops with API_DELAY_MS=0."
}

Write-Host '== Reset seed data =='
try {
  $null = Invoke-WebRequest -Uri 'http://localhost:3333/api/__reset' -Method Post -UseBasicParsing -TimeoutSec 5
  Write-Host '[ok] seed data reset'
} catch {
  Write-Host '[warn] reset endpoint not available, continuing'
}

Write-Host '== k6 smoke =='
k6 run --summary-export="$OutDir\k6-smoke-summary.json" performance/k6/smoke.js
if ($LASTEXITCODE -ne 0) { $Failures += 'k6 smoke' }

if (-not $SkipLoad) {
  Write-Host '== k6 load (5 to 20 VUs, about 5 minutes) =='
  k6 run --summary-export="$OutDir\k6-load-summary.json" performance/k6/load.js
  if ($LASTEXITCODE -ne 0) { $Failures += 'k6 load' }
}

if (-not $SkipLoad) {
  Write-Host '== k6 mixed read/write (16 read + 4 write VUs, about 2 minutes) =='
  k6 run --summary-export="$OutDir\k6-mixed-summary.json" performance/k6/mixed.js
  if ($LASTEXITCODE -ne 0) { $Failures += 'k6 mixed' }
}

Write-Host '== Lighthouse (dashboard, with budget) =='
npx -y lighthouse http://localhost:4200 --output html --output json `
  --output-path "$OutDir\lighthouse-dashboard" `
  --chrome-flags="--headless=new" `
  --budget-path=performance/lighthouse/budget.json `
  --no-enable-error-reporting --quiet
if ($LASTEXITCODE -ne 0) { $Failures += 'lighthouse budget' }

Write-Host '== Summary =='
$Lines = @("# Performance run $Stamp", '', "Environment: local Risk Ops (API_DELAY_MS=0)", '')

$LoadJson = Join-Path $OutDir 'k6-load-summary.json'
if (Test-Path $LoadJson) {
  $K6Line = node -e "const m=require(process.argv[1]).metrics;const f=m.http_req_failed;const rate=(f.rate!==undefined?f.rate:(f.value||0));console.log('- k6 load: '+m.http_reqs.count+' requests, p(95) '+m.http_req_duration['p(95)'].toFixed(2)+' ms, error rate '+(rate*100).toFixed(2)+'%')" $LoadJson
  if ($LASTEXITCODE -eq 0 -and $K6Line) {
    $Lines += $K6Line
  } else {
    $Failures += 'k6 summary'
  }
}

$MixedJson = Join-Path $OutDir 'k6-mixed-summary.json'
if (Test-Path $MixedJson) {
  $MixedLine = node -e "const m=require(process.argv[1]).metrics;console.log('- k6 mixed (80% read / 20% write): list p(95) '+m['http_req_duration{name:list}']['p(95)'].toFixed(2)+' ms, create p(95) '+m['http_req_duration{name:create}']['p(95)'].toFixed(2)+' ms, checks passed '+m.checks.passes)" $MixedJson
}

$LhJson = Join-Path $OutDir 'lighthouse-dashboard.report.json'
if (Test-Path $LhJson) {
  # Node parses the report: PowerShell 5.1 ConvertFrom-Json chokes on
  # case-insensitive duplicate keys inside Lighthouse i18n data.
  $LhLine = node -e "const r=require(process.argv[1]);const a=r.audits;console.log(('- Lighthouse: score '+Math.round(r.categories.performance.score*100)+', LCP '+a['largest-contentful-paint'].displayValue+', CLS '+a['cumulative-layout-shift'].displayValue+', TBT '+a['total-blocking-time'].displayValue).replace(/\u00a0/g,' '))" $LhJson
  if ($LASTEXITCODE -eq 0 -and $LhLine) {
    $Lines += $LhLine
  } else {
    $Failures += 'lighthouse summary'
  }
}

if ($Failures.Count -gt 0) {
  $Lines += '', "FAILED: $($Failures -join ', ')"
} else {
  $Lines += '', 'All thresholds and budgets passed.'
}
$Lines | Set-Content (Join-Path $OutDir 'summary.md') -Encoding UTF8
$Lines | ForEach-Object { Write-Host $_ }
Write-Host "Artifacts: $OutDir"

if ($Failures.Count -gt 0) { exit 1 }
