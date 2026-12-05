param(
    [Parameter(Mandatory)] [string]$RecordsDirectory,
    [string]$OutputFile = ''
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$records = [System.IO.Path]::GetFullPath((Join-Path $root $RecordsDirectory))
if (-not (Test-Path -LiteralPath $records -PathType Container)) { throw "Records directory not found: $records" }
if ([string]::IsNullOrWhiteSpace($OutputFile)) {
    $OutputFile = Join-Path $RecordsDirectory 'oracle-measurement-report.json'
}
$output = [System.IO.Path]::GetFullPath((Join-Path $root $OutputFile))

$records = @(Get-ChildItem -LiteralPath $records -Recurse -File -Filter '*.json' | ForEach-Object {
    $json = Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json
    if ($json.schemaVersion -eq 'pilot-execution-v1') { $json }
})
if ($records.Count -eq 0) { throw 'No pilot-execution-v1 records found; no denominator can be reported.' }

$rows = foreach ($group in ($records | Group-Object scenarioId | Sort-Object Name)) {
    $oracle = @($group.Group | ForEach-Object { $_.oracle })
    [ordered]@{
        scenarioId = $group.Name
        denominator = $group.Count
        oracleExecuted = @($oracle | Where-Object executed).Count
        pass = @($oracle | Where-Object outcome -eq 'PASS').Count
        fail = @($oracle | Where-Object outcome -eq 'FAIL').Count
        unknown = @($oracle | Where-Object outcome -eq 'UNKNOWN').Count
        notExecuted = @($oracle | Where-Object { $_.outcome -notin @('PASS','FAIL','UNKNOWN') }).Count
    }
}
$report = [ordered]@{
    generatedAt = [DateTimeOffset]::UtcNow.ToString('o')
    sourceDirectory = $RecordsDirectory
    denominator = $records.Count
    oracleExecuted = @($records | Where-Object { $_.oracle.executed }).Count
    pass = @($records | Where-Object { $_.oracle.outcome -eq 'PASS' }).Count
    fail = @($records | Where-Object { $_.oracle.outcome -eq 'FAIL' }).Count
    unknown = @($records | Where-Object { $_.oracle.outcome -eq 'UNKNOWN' }).Count
    notExecuted = @($records | Where-Object { $_.oracle.outcome -notin @('PASS','FAIL','UNKNOWN') }).Count
    scenarios = $rows
}
New-Item -ItemType Directory -Path (Split-Path -Parent $output) -Force | Out-Null
$report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $output -Encoding utf8
Write-Output "ORACLE_MEASUREMENT_AUDIT_PASS: denominator=$($report.denominator), oracleExecuted=$($report.oracleExecuted), report=$output"
