# publish-report.ps1
# Publish the locally generated Allure report to GitHub Pages (gh-pages branch).
# Usage: run from the risk-ops-at project root:
#   .\publish-report.ps1                      (main report, site root)
#   .\publish-report.ps1 -SubPath failure-demo (demo report, sub folder)
# Prerequisite: full regression done and report generated:
#   cd functional; .\mvnw.cmd -pl test-suites allure:report
# NOTE: keep this file ASCII-only. Windows PowerShell 5.1 misreads
# UTF-8 without BOM and breaks on non-ASCII characters.

param(
    [string]$SubPath = '',
    [switch]$Yes
)

$ErrorActionPreference = 'Stop'

if ($SubPath -and $SubPath -notmatch '^[A-Za-z0-9/_-]+$') {
    throw "Invalid -SubPath: $SubPath"
}

$ReportDir = Join-Path $PWD 'functional\test-suites\target\site\allure-maven-plugin'
$Branch = 'gh-pages'

function Invoke-Git {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$GitArgs)
    & git @GitArgs
    if ($LASTEXITCODE -ne 0) {
        throw "git $($GitArgs -join ' ') failed with exit code $LASTEXITCODE"
    }
}

# Guard 1: must run inside a git repository
& git rev-parse --is-inside-work-tree *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'Not a git repository. Run this from the risk-ops-at project root.'
}

# Guard 2: report must exist
$IndexHtml = Join-Path $ReportDir 'index.html'
if (-not (Test-Path $IndexHtml)) {
    throw "Report not found: $IndexHtml. Generate it first: cd functional; .\mvnw.cmd -pl test-suites allure:report"
}

# Guard 3: no sensitive file names inside the report
$Sensitive = Get-ChildItem $ReportDir -Recurse -File |
    Where-Object { $_.Name -in @('.env', 'settings.xml') -or $_.Extension -in @('.pem', '.key') }
if ($Sensitive) {
    throw "Sensitive files found in report dir, publishing stopped: $($Sensitive.FullName -join ', ')"
}

$RemoteUrl = (& git remote get-url origin).Trim()
$MainCommit = (& git rev-parse --short HEAD).Trim()
$ReportTime = (Get-Item $IndexHtml).LastWriteTime.ToString('yyyy-MM-dd HH:mm:ss')

Write-Host ''
Write-Host 'About to publish Allure report to GitHub Pages:'
Write-Host "  Report dir:   $ReportDir"
Write-Host "  Generated at: $ReportTime"
Write-Host "  Code commit:  $MainCommit"
Write-Host "  Target repo:  $RemoteUrl (branch $Branch)"
Write-Host "  Target path:  $(if ($SubPath) { $SubPath } else { '(site root)' })"
Write-Host ''
if (-not $Yes) {
    Write-Host 'Confirm the scenario count and pass rate match what you will present.'
    $Answer = Read-Host 'Type y to publish'
    if ($Answer -ne 'y') {
        Write-Host 'Cancelled, nothing published.'
        return
    }
}

$TempDir = Join-Path $env:TEMP ("risk-ops-at-pages-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $TempDir | Out-Null

try {
    Push-Location $TempDir
    try {
        Invoke-Git init -q
        Invoke-Git remote add origin $RemoteUrl

        # Update existing gh-pages if present, otherwise create orphan branch.
        # Use ls-remote to probe: git fetch on a missing branch writes to
        # stderr, which PowerShell 5.1 turns into a terminating error.
        cmd /c "git ls-remote --exit-code origin refs/heads/$Branch >nul 2>&1"
        if ($LASTEXITCODE -eq 0) {
            Invoke-Git fetch -q --depth 1 origin $Branch
            Invoke-Git checkout -q -B $Branch FETCH_HEAD
        } else {
            Invoke-Git checkout -q --orphan $Branch
        }

        # Decide target folder inside the branch.
        # Main publish clears the root but preserves failure-demo;
        # sub-path publish only clears its own folder.
        if ($SubPath) {
            $TargetDir = Join-Path $TempDir $SubPath
            if (Test-Path $TargetDir) {
                Remove-Item $TargetDir -Recurse -Force
            }
            New-Item -ItemType Directory -Path $TargetDir -Force | Out-Null
        } else {
            $TargetDir = $TempDir
            Get-ChildItem $TempDir -Force |
                Where-Object { $_.Name -notin @('.git', 'history.jsonl', 'failure-demo', 'performance') } |
                Remove-Item -Recurse -Force
        }

        # Copy new report into target folder
        Copy-Item (Join-Path $ReportDir '*') $TargetDir -Recurse -Force

        # .nojekyll stops GitHub Pages Jekyll processing
        New-Item -ItemType File -Path (Join-Path $TempDir '.nojekyll') -Force | Out-Null

        Invoke-Git add -A
        $Stamp = Get-Date -Format 'yyyy-MM-dd HH:mm'
        $Label = if ($SubPath) { $SubPath } else { 'main' }
        Invoke-Git commit -q -m "report: Allure report [$Label] $Stamp (main $MainCommit)"
        Invoke-Git push -q origin $Branch
    }
    finally {
        Pop-Location
    }

    Write-Host ''
    Write-Host 'Published. Report URL (after enabling Pages once):'
    if ($SubPath) {
        Write-Host "  https://hzleung.github.io/risk-ops-at/$SubPath/"
    } else {
        Write-Host '  https://hzleung.github.io/risk-ops-at/'
    }
    Write-Host 'Usually live within about a minute.'
}
finally {
    if (Test-Path $TempDir) {
        Remove-Item $TempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}
