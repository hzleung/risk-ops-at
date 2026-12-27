# publish-performance.ps1
# Publish the latest performance artifacts to GitHub Pages (gh-pages branch)
# under /performance/. Only that folder is replaced; the Allure reports at
# the site root and /failure-demo/ are untouched.
# Usage (from risk-ops-at root, after a full run-perf.ps1 run):
#   .\performance\publish-performance.ps1
# NOTE: keep this file ASCII-only (Windows PowerShell 5.1 encoding).

param([switch]$Yes)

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
  (Test-Path (Join-Path $_.FullName 'lighthouse-dashboard.report.json')) -and
  (Test-Path (Join-Path $_.FullName 'k6-load-summary.json'))
} | Select-Object -First 1
if (-not $Latest) {
  throw 'No complete performance artifacts found. Run .\performance\run-perf.ps1 (full, without -SkipLoad) first.'
}
$SourceDir = $Latest.FullName
Write-Host "Publishing artifacts from: $SourceDir"
Get-Content (Join-Path $SourceDir 'summary.md') | ForEach-Object { Write-Host "  $_" }

$SummaryCheck = Get-Content (Join-Path $SourceDir 'summary.md') -Raw
if ($SummaryCheck -match 'FAILED:') {
  throw 'Latest run FAILED its gates. Fix and rerun run-perf.ps1 instead of publishing a failed run.'
}

node (Join-Path $Root 'performance\k6\generate-report.mjs') $SourceDir (Join-Path $SourceDir 'k6.html')
if ($LASTEXITCODE -ne 0) { throw 'k6 report generation failed' }
node (Join-Path $Root 'performance\generate-performance-index.mjs') `
  $SourceDir `
  (Join-Path $Root 'performance\artifacts\lighthouse-prod-dashboard.report.json') `
  (Join-Path $Root 'performance\artifacts\lighthouse-prod-dashboard.report.html')
if ($LASTEXITCODE -ne 0) { throw 'Performance index generation failed' }

if (-not $Yes) {
  $Answer = Read-Host 'Type y to publish to /performance/'
  if ($Answer -ne 'y') {
    Write-Host 'Cancelled, nothing published.'
    return
  }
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

    Copy-Item (Join-Path $SourceDir '*') $TargetDir -Recurse -Force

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
