param(
    [string]$ResultsRoot = "artifacts/results"
)

$ErrorActionPreference = 'Stop'

$factorMap = @{
    targetAmbiguity = 'TARGET_AMBIGUITY'
    evidenceConflict = 'EVIDENCE_CONFLICT'
    actionImpact = 'ACTION_IMPACT_OR_REVERSIBILITY'
    sideEffectSignal = 'REGRESSION_OR_SIDE_EFFECT_SIGNAL'
}

$enumValues = @{
    SINGLE_INTENT_MATCH = 0
    ONE_LEADING_PLAUSIBLE = 1
    MULTIPLE_PLAUSIBLE = 2
    SOURCES_AGREE = 0
    INCOMPLETE_NOT_CONTRADICTORY = 1
    SOURCES_CONFLICT = 2
    READ_ONLY_IDEMPOTENT_RESETTABLE = 0
    STATE_CHANGING_REVERSIBLE = 1
    IRREVERSIBLE_OR_NOT_RESETTABLE = 2
    EXPECTED_INTACT = 0
    CONCERN = 1
    DIRECT_WRONG_BEHAVIOR_OR_SIDE_EFFECT = 2
}

$written = 0
Get-ChildItem -Path $ResultsRoot -Recurse -Filter 'risk-facts-review.properties' -File | ForEach-Object {
    $review = @{}
    foreach ($line in Get-Content $_.FullName) {
        if ($line -match '^([^#][^=]*)=(.*)$') { $review[$matches[1].Trim()] = $matches[2].Trim() }
    }
    if ($review['review.status'] -ne 'APPROVED') { return }
    $required = @('targetAmbiguity','evidenceConflict','actionImpact','sideEffectSignal')
    if (($required | Where-Object { [string]::IsNullOrWhiteSpace($review["risk.fact.$_"]) }).Count -gt 0) {
        throw "Approved review is missing a factor: $($_.FullName)"
    }

    $lines = @(
        '# Materialized only from an approved per-run evidence review; historical pilot records are untouched.'
    )
    foreach ($key in $required) {
        $value = $review["risk.fact.$key"]
        if (-not $enumValues.ContainsKey($value)) { throw "Unsupported approved enum '$value' in $($_.FullName)" }
        $factor = $factorMap[$key]
        $sourceKey = "risk.fact.source.$($factor -replace '_','_')"
        $source = $review[$sourceKey]
        if ([string]::IsNullOrWhiteSpace($source)) { throw "Approved review is missing source for ${factor}: $($_.FullName)" }
        $lines += "risk.$factor.score=$($enumValues[$value])"
        $lines += "risk.$factor.source=$source"
        $lines += "risk.$factor.evidence=Approved permitted-evidence fact: $value"
    }
    $out = Join-Path $_.Directory.FullName 'risk-facts.properties'
    Set-Content -Path $out -Value $lines -Encoding UTF8
    $written++
}
Write-Output "materialized=$written"
