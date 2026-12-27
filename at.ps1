param(
  [Parameter(Mandatory = $true, Position = 0)]
  [ValidateSet('run', 'report', 'publish')]
  [string]$Command,

  [Parameter(Mandatory = $true, Position = 1)]
  [ValidateSet('at', 'pt', 'all')]
  [string]$Target,

  [string]$Env = 'dev',
  [string]$Tags = '@smoke and not @wip and not @quarantine',
  [switch]$SkipLoad
)

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
$FunctionalReport = Join-Path $Root 'functional\test-suites\target\site\allure-maven-plugin\index.html'
$ArtifactsRoot = Join-Path $Root 'performance\artifacts'

function Invoke-AtTests {
  Write-Host "== AT ($Env, tags: $Tags) =="
  Push-Location (Join-Path $Root 'functional')
  try {
    & .\mvnw.cmd -B -ntp -pl test-suites -am clean verify "-Dtest.env=$Env" "-Dcucumber.filter.tags=$Tags"
    if ($LASTEXITCODE -ne 0) { throw "AT run failed with exit code $LASTEXITCODE" }
    $AllureResults = Join-Path $Root 'functional\test-suites\target\allure-results'
    $Commit = (& git -C $Root rev-parse --short HEAD).Trim()
    @("Test environment=$Env", "Test source commit=$Commit", 'Runner=Java 21 / Maven') |
      Set-Content (Join-Path $AllureResults 'environment.properties') -Encoding ASCII
  }
  finally { Pop-Location }
}

function Invoke-PerformanceTests {
  Write-Host '== PT (K6 and Lighthouse) =='
  $PerfRunner = Join-Path $Root 'performance\run-perf.ps1'
  if ($SkipLoad) { & $PerfRunner -SkipLoad } else { & $PerfRunner }
  if ($LASTEXITCODE -ne 0) { throw "PT run failed with exit code $LASTEXITCODE" }
}

function Get-LatestPerformanceRun {
  if (-not (Test-Path $ArtifactsRoot)) { throw "Performance artifacts not found: $ArtifactsRoot" }
  $Latest = Get-ChildItem $ArtifactsRoot -Directory |
    Sort-Object Name -Descending |
    Where-Object { Test-Path (Join-Path $_.FullName 'summary.md') } |
    Select-Object -First 1
  if (-not $Latest) { throw 'No performance run found. Run .\at.ps1 run pt first.' }
  return $Latest
}

function New-AtReport {
  Write-Host '== Generate AT Allure report =='
  Push-Location (Join-Path $Root 'functional')
  try {
    & .\mvnw.cmd -B -ntp -pl test-suites allure:report
    if ($LASTEXITCODE -ne 0) { throw "Allure report generation failed with exit code $LASTEXITCODE" }
  }
  finally { Pop-Location }
  if (-not (Test-Path $FunctionalReport)) { throw "Allure report was not generated: $FunctionalReport" }
  Write-Host "AT report: $FunctionalReport"
}

function New-PerformanceReport {
  $Run = Get-LatestPerformanceRun
  $LoadSummary = Join-Path $Run.FullName 'k6-load-summary.json'
  if (Test-Path $LoadSummary) {
    $Generator = Join-Path $Root 'performance\k6\generate-report.mjs'
    $K6Report = Join-Path $Run.FullName 'k6.html'
    & node $Generator $Run.FullName $K6Report
    if ($LASTEXITCODE -ne 0) { throw "K6 report generation failed with exit code $LASTEXITCODE" }
  }
  $IndexGenerator = Join-Path $Root 'performance\generate-performance-index.mjs'
  $HostedJson = Join-Path $ArtifactsRoot 'lighthouse-prod-dashboard.report.json'
  $HostedHtml = Join-Path $ArtifactsRoot 'lighthouse-prod-dashboard.report.html'
  & node $IndexGenerator $Run.FullName $HostedJson $HostedHtml
  if ($LASTEXITCODE -ne 0) { throw "Performance index generation failed with exit code $LASTEXITCODE" }
  Write-Host "PT run folder: $($Run.FullName)"
  Write-Host 'Available: performance index, K6 summary/dashboard, Lighthouse HTML/JSON, and performance-summary.json.'
  Write-Host "PT index: $(Join-Path $Run.FullName 'index.html')"
  if (Test-Path (Join-Path $Run.FullName 'k6.html')) {
    Write-Host "K6 summary report: $(Join-Path $Run.FullName 'k6.html')"
  }
  Write-Host "Run summary: $(Join-Path $Run.FullName 'summary.md')"
}

function Test-AtReportReady {
  if (-not (Test-Path $FunctionalReport)) {
    throw "AT report not found. Run .\at.ps1 report at first. Expected: $FunctionalReport"
  }
}

function Test-PerformancePublishReady {
  $Run = Get-LatestPerformanceRun
  foreach ($Name in 'summary.md', 'lighthouse-dashboard.report.html', 'lighthouse-dashboard.report.json', 'k6-load-summary.json') {
    if (-not (Test-Path (Join-Path $Run.FullName $Name))) {
      throw "PT publish requires a complete K6 and Lighthouse run. Missing $Name in $($Run.Name)."
    }
  }
  $Summary = Get-Content (Join-Path $Run.FullName 'summary.md') -Raw
  if ($Summary -match 'FAILED:') { throw "PT run $($Run.Name) failed its gates; refusing to publish." }
}

switch ($Command) {
  'run' {
    if ($Target -in @('at', 'all')) { Invoke-AtTests }
    if ($Target -in @('pt', 'all')) { Invoke-PerformanceTests }
  }
  'report' {
    if ($Target -in @('at', 'all')) { New-AtReport }
    if ($Target -in @('pt', 'all')) { New-PerformanceReport }
  }
  'publish' {
    if ($Target -in @('at', 'all')) { Test-AtReportReady }
    if ($Target -in @('pt', 'all')) { Test-PerformancePublishReady }
    Write-Host "Publishing target: $Target"
    if ($Target -in @('at', 'all')) {
      Write-Host "  AT report: $FunctionalReport -> GitHub Pages site root"
    }
    if ($Target -in @('pt', 'all')) {
      $Run = Get-LatestPerformanceRun
      Write-Host "  PT run: $($Run.Name) -> GitHub Pages /performance/"
      Get-Content (Join-Path $Run.FullName 'summary.md') | ForEach-Object { Write-Host "    $_" }
    }
    $Answer = Read-Host 'Type y to publish the selected report(s)'
    if ($Answer -ne 'y') { Write-Host 'Cancelled, nothing published.'; break }
    if ($Target -in @('at', 'all')) { & (Join-Path $Root 'publish-report.ps1') -Yes }
    if ($Target -in @('pt', 'all')) { & (Join-Path $Root 'performance\publish-performance.ps1') -Yes }
  }
}
