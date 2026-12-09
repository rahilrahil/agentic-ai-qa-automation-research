param(
    [Parameter(Mandatory)]
    [ValidateSet('Snapshot', 'Restore')]
    [string]$Mode,
    [string]$SnapshotPath = 'artifacts/baselines/orangehrm_research.sql'
)

$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$MysqlBin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin'
$DumpTool = Join-Path $MysqlBin 'mysqldump.exe'
$ClientTool = Join-Path $MysqlBin 'mysql.exe'
$Snapshot = [System.IO.Path]::GetFullPath((Join-Path $ResearchRoot $SnapshotPath))
$Database = 'orangehrm_research'
$ApplicationUser = 'orangehrm_app'
$ApplicationPassword = $env:ORANGEHRM_APP_DB_PASSWORD
$Password = if ($env:ORANGEHRM_DB_ROOT_PASSWORD) { $env:ORANGEHRM_DB_ROOT_PASSWORD } else { '' }

if ([string]::IsNullOrWhiteSpace($ApplicationPassword)) {
    throw "Set ORANGEHRM_APP_DB_PASSWORD before restoring the OrangeHRM research database."
}

if (-not (Test-Path -LiteralPath $ClientTool -PathType Leaf)) {
    throw "MariaDB client was not found: $ClientTool"
}
if ($Mode -eq 'Snapshot' -and -not (Test-Path -LiteralPath $DumpTool -PathType Leaf)) {
    throw "MariaDB dump tool was not found: $DumpTool"
}

$parent = Split-Path -Parent $Snapshot
New-Item -ItemType Directory -Path $parent -Force | Out-Null
$common = @('--protocol=tcp', '--host=127.0.0.1', '--port=3306', '--user=root', "--password=$Password")

if ($Mode -eq 'Snapshot') {
    & $DumpTool @common '--single-transaction' '--routines' '--events' '--databases' $Database '--result-file' $Snapshot
    if ($LASTEXITCODE -ne 0) { throw "OrangeHRM database snapshot failed" }
    Write-Output "OrangeHRM database snapshot created at $Snapshot"
    exit 0
}

if (-not (Test-Path -LiteralPath $Snapshot -PathType Leaf)) {
    throw "OrangeHRM database snapshot is missing: $Snapshot"
}
# The verified dump contains CREATE DATABASE and USE statements. Feed the dump
# on stdin instead of using mysql's interactive `source` command: the latter
# can report SQL errors while leaving a misleading zero process exit code.
Get-Content -LiteralPath $Snapshot -Raw | & $ClientTool @common
if ($LASTEXITCODE -ne 0) { throw "OrangeHRM database restore failed" }

# The SQL dump does not contain MariaDB account grants. Recreate the exact
# application account declared by the checked-in OrangeHRM configuration so
# the web application can authenticate after every clean restore.
$grantSql = @"
CREATE USER IF NOT EXISTS '$ApplicationUser'@'localhost' IDENTIFIED BY '$ApplicationPassword';
ALTER USER '$ApplicationUser'@'localhost' IDENTIFIED BY '$ApplicationPassword';
GRANT ALL PRIVILEGES ON $Database.* TO '$ApplicationUser'@'localhost';
CREATE USER IF NOT EXISTS '$ApplicationUser'@'127.0.0.1' IDENTIFIED BY '$ApplicationPassword';
ALTER USER '$ApplicationUser'@'127.0.0.1' IDENTIFIED BY '$ApplicationPassword';
GRANT ALL PRIVILEGES ON $Database.* TO '$ApplicationUser'@'127.0.0.1';
FLUSH PRIVILEGES;
"@
$grantSql | & $ClientTool @common
if ($LASTEXITCODE -ne 0) { throw "OrangeHRM application-user grant failed" }

$verification = & $ClientTool @common '--batch' '--skip-column-names' '--execute' "SELECT COUNT(*) FROM $Database.hs_hr_employee; SELECT name FROM $Database.hs_hr_config WHERE name='instance.identifier';"
if ($LASTEXITCODE -ne 0 -or $verification.Count -lt 2 -or [string]::IsNullOrWhiteSpace($verification[0]) -or [string]::IsNullOrWhiteSpace($verification[1])) {
    throw "OrangeHRM database restore verification failed"
}
Write-Output "OrangeHRM database restored and verified from $Snapshot"
