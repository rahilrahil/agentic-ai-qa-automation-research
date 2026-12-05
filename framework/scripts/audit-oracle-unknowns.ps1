param(
    [string]$ResultsRoot = 'artifacts/results'
)

$ErrorActionPreference = 'Stop'
$records = Get-ChildItem -LiteralPath $ResultsRoot -Recurse -Filter '*full.json' -File
$unknown = @()
foreach ($record in $records) {
    $data = Get-Content -LiteralPath $record.FullName -Raw | ConvertFrom-Json
    if ([string]$data.oracle.outcome -eq 'UNKNOWN') {
        $evidence = [string]$data.oracle.evidence
        $cause = if ($evidence -match 'NoSuchSessionException') { 'BROWSER_SESSION_CLOSED_BEFORE_ORACLE' }
                 elseif ($evidence -match 'oracle unavailable') { 'ORACLE_RUNTIME_UNAVAILABLE' }
                 else { 'UNCLASSIFIED_UNKNOWN' }
        $unknown += [pscustomobject]@{
            record = $record.FullName
            scenarioId = $data.scenarioId
            repeat = $data.repeatNumber
            cause = $cause
            evidence = $evidence
            historical = $true
        }
    }
}

$report = [pscustomobject]@{
    generatedAt = (Get-Date).ToUniversalTime().ToString('o')
    historicalRecordsScanned = $records.Count
    unknownCount = $unknown.Count
    unknownRecords = $unknown
    policy = 'Historical records are immutable. Unknown is never converted to PASS; fresh runs must persist a concrete PASS/FAIL/UNKNOWN outcome.'
}
$output = Join-Path $ResultsRoot 'oracle-unknown-resolution.json'
$report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $output -Encoding UTF8
if ($unknown | Where-Object cause -eq 'UNCLASSIFIED_UNKNOWN') {
    throw 'At least one UNKNOWN oracle record has an unclassified cause.'
}
Write-Output "ORACLE_UNKNOWN_AUDIT_PASS: scanned=$($records.Count), unknown=$($unknown.Count), report=$output"
