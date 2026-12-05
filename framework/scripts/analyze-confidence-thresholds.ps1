param(
    [Parameter(Mandatory = $true)]
    [string]$FullResultsDirectory,
    [string]$ReportPath = (Join-Path $PSScriptRoot '..\artifacts\confidence-threshold-analysis.json')
)

$ErrorActionPreference = 'Stop'
$candidates = @(60, 70, 80, 90)
if (-not (Test-Path -LiteralPath $FullResultsDirectory)) {
    throw "Full results directory not found: $FullResultsDirectory"
}

$files = @(Get-ChildItem -LiteralPath $FullResultsDirectory -Filter 'PILOT-*-repeat-*-full.json' -File)
$records = @($files | ForEach-Object { Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json })
if ($records.Count -ne 50) {
    throw "Expected 50 full pilot records; found $($records.Count)."
}

$confidenceValues = @($records | Where-Object { $null -ne $_.diagnosis.confidencePercent } |
    ForEach-Object { [int]$_.diagnosis.confidencePercent })
$evaluations = @($candidates | ForEach-Object {
    $threshold = [int]$_
    $eligible = @($confidenceValues | Where-Object { $_ -ge $threshold }).Count
    # Recovery was deliberately gated during this pilot. Without an executed
    # recovery, false-healing rate is undefined and must not be fabricated.
    $recoveryAttempts = @($records | Where-Object { $_.recovery.executed -eq $true -and
        $null -ne $_.diagnosis.confidencePercent -and
        $_.diagnosis.confidencePercent -ge $threshold }).Count
    [ordered]@{
        thresholdPercent = $threshold
        eligibleCaseCoverage = $eligible
        recoveryAttempts = $recoveryAttempts
        falseHealingRate = $null
        selectionEligible = ($recoveryAttempts -gt 0)
        exclusionReason = if ($recoveryAttempts -eq 0) { 'false-healing-rate-undefined-without-recovery-attempts' } else { $null }
    }
})

$report = [ordered]@{
    generatedAt = (Get-Date).ToUniversalTime().ToString('o')
    sourceDirectory = (Resolve-Path -LiteralPath $FullResultsDirectory).Path
    recordCount = $records.Count
    diagnosedRecordCount = $confidenceValues.Count
    confidenceValues = $confidenceValues
    candidates = $evaluations
    selectionStatus = 'BLOCKED_NO_MEASURED_RECOVERY'
    selectedThresholdPercent = $null
    reason = 'All pilot runs had recovery denied because the threshold was not frozen; no candidate has a defined false-healing rate.'
    heldOutFreezePermitted = $false
}

$parent = Split-Path -Parent $ReportPath
New-Item -ItemType Directory -Force -Path $parent | Out-Null
$report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $ReportPath -Encoding UTF8

Write-Output "THRESHOLD_RECORDS=$($records.Count)"
Write-Output "THRESHOLD_DIAGNOSED=$($confidenceValues.Count)"
foreach ($evaluation in $evaluations) {
    Write-Output ("THRESHOLD_{0}_ELIGIBLE={1};RECOVERY_ATTEMPTS={2};FALSE_HEALING_RATE=UNDEFINED" -f `
        $evaluation.thresholdPercent, $evaluation.eligibleCaseCoverage, $evaluation.recoveryAttempts)
}
Write-Output "THRESHOLD_SELECTION=$($report.selectionStatus)"
throw 'No threshold can be frozen: false-healing measurements are undefined without executed recovery attempts.'
