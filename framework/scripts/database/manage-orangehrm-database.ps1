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
$Password = if ($env:ORANGEHRM_DB_ROOT_PASSWORD) { $env:ORANGEHRM_DB_ROOT_PASSWORD } else { '' }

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
& $ClientTool @common '--database' $Database '--execute' "source $Snapshot"
if ($LASTEXITCODE -ne 0) { throw "OrangeHRM database restore failed" }
Write-Output "OrangeHRM database restored from $Snapshot"
