$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$Repo = Split-Path -Parent $FrameworkRoot
$env:JAVA_HOME = Join-Path $Repo 'runtime\jdk-21'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Tell start-faulted-research-app.ps1 which MariaDB data directory and ini file
# to use when it restarts MariaDB after each fault activation/reset cycle.
# Without these, it falls back to data-recovery-20261204 (InnoDB-corrupted) and
# the missing my-research-recovery.ini, causing every OrangeHRM entry to fail.
$env:ORANGEHRM_MYSQL_DATA_DIRECTORY = Join-Path $Repo 'runtime\xampp\mysql\data-fresh-20261208'
$env:ORANGEHRM_MYSQL_INI_FILE = Join-Path $Repo 'runtime\xampp\mysql\my-research-fresh.ini'
$env:ORANGEHRM_HTTPD_CONF = Join-Path $Repo 'runtime\xampp\apache\conf\httpd.conf'

Set-Location $FrameworkRoot

# Pre-start OrangeHRM servers in this tab's process context before the matrix begins.
# Windows terminal tabs use a Job Object for all child processes. Servers started here
# survive each Maven run ending (Maven exits but this tab's PowerShell keeps the Job
# Object open) so they remain available for all 180 entries.
# Without this pre-start, the first entry's "Given the OrangeHRM baseline is available"
# finds no server on port 8080 and fails; the reset step is then Cucumber-skipped,
# causing a cascade where every subsequent entry also fails at "Given".
Write-Host "=== Pre-starting OrangeHRM servers for matrix run ==="
& (Join-Path $Repo 'start-research-apps.ps1')
Write-Host "=== OrangeHRM servers ready -- starting 180-entry matrix ==="

& ".\scripts\run-comparison-matrix.ps1" `
    -OutputDirectory "artifacts/results/comparison-matrix-orange-20261208" `
    -ReviewMap "config/comparison-review-map-180-orange.properties" `
    -Dataset "pilot" `
    -ScenarioPermitted `
    -HardStop $false `
    -Resume `
    2>&1 | Tee-Object -FilePath (Join-Path $Repo 'logs\orange-matrix-20261208.log') -Append
