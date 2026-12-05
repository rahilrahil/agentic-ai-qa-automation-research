param(
    [Parameter(Mandatory)]
    [string]$OutputDirectory,
    [Parameter(Mandatory)]
    [string]$ReviewMap,
    [Parameter(Mandatory)]
    [ValidateSet('development', 'pilot', 'held-out')]
    [string]$Dataset,
    [Parameter(Mandatory)]
    [switch]$ScenarioPermitted,
    [Parameter(Mandatory)]
    [bool]$HardStop,
    [string]$SandboxManifest = 'config/sandbox-interlocks.properties',
    [string]$FrozenConfigurationManifest = 'config/frozen-held-out.properties',
    [string]$EffectiveConfiguration = 'src/main/resources/framework.properties',
    [switch]$PlanOnly
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$Maven = Join-Path (Split-Path -Parent $FrameworkRoot) 'runtime\maven-3.9.16\bin\mvn.cmd'
$Output = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $OutputDirectory))
$Map = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $ReviewMap))
$Manifest = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $SandboxManifest))
$FrozenManifest = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $FrozenConfigurationManifest))
$EffectiveConfig = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $EffectiveConfiguration))

if (-not (Test-Path -LiteralPath $Maven -PathType Leaf)) { throw "Pinned Maven runtime not found: $Maven" }
if (-not (Test-Path -LiteralPath $Map -PathType Leaf)) { throw "Approved review map not found: $Map" }
if (-not (Test-Path -LiteralPath $Manifest -PathType Leaf)) { throw "B2 sandbox manifest not found: $Manifest" }

function Get-CanonicalSettings([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { throw "Effective configuration not found: $Path" }
    $pairs = foreach ($line in Get-Content -LiteralPath $Path) {
        $trimmed = $line.Trim()
        if ($trimmed -eq '' -or $trimmed.StartsWith('#') -or -not $trimmed.Contains('=')) { continue }
        $parts = $trimmed.Split('=', 2)
        if ([string]::IsNullOrWhiteSpace($parts[0])) { throw "Invalid effective configuration line: $line" }
        "{0}={1}" -f $parts[0].Trim(), $parts[1].Trim()
    }
    (($pairs | Sort-Object) -join "`n") + "`n"
}

function Get-Sha256([string]$Value) {
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($Value)
        (($sha.ComputeHash($bytes) | ForEach-Object { $_.ToString('x2') }) -join '')
    }
    finally { $sha.Dispose() }
}

if ($Dataset -eq 'held-out') {
    if (-not (Test-Path -LiteralPath $FrozenManifest -PathType Leaf)) {
        throw "Held-out execution requires a frozen configuration manifest: $FrozenManifest"
    }
    $expected = (Get-Content -LiteralPath $FrozenManifest | Where-Object { $_ -match '^sha256=' } | Select-Object -First 1)
    if ([string]::IsNullOrWhiteSpace($expected)) { throw "Frozen configuration manifest has no sha256 digest: $FrozenManifest" }
    $actual = Get-Sha256 (Get-CanonicalSettings $EffectiveConfig)
    if ($expected.Trim() -ne "sha256=$actual") {
        throw "Effective configuration differs from the frozen held-out settings."
    }
}
if (Test-Path -LiteralPath $Output) {
    $entries = Get-ChildItem -LiteralPath $Output -Force
    if ($entries.Count -gt 0) { throw "Comparison output must be new or empty: $Output" }
} else {
    New-Item -ItemType Directory -Path $Output -Force | Out-Null
}

$reviews = [ordered]@{}
foreach ($line in Get-Content -LiteralPath $Map) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith('#')) { continue }
    $parts = $line.Split('=', 2)
    if ($parts.Count -ne 2 -or [string]::IsNullOrWhiteSpace($parts[0]) -or [string]::IsNullOrWhiteSpace($parts[1])) {
        throw "Review map lines must use scenarioId=approvedReviewPath: $line"
    }
    $scenarioId = $parts[0].Trim()
    $review = [System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $parts[1].Trim()))
    if ($reviews.Contains($scenarioId)) { throw "Duplicate review-map scenario: $scenarioId" }
    if (-not (Test-Path -LiteralPath $review -PathType Leaf)) { throw "Approved review file not found for $scenarioId : $review" }
    $reviews[$scenarioId] = $review
}
if ($reviews.Count -ne 6) { throw "Exactly 6 revised comparison scenarios are required; review map contains $($reviews.Count)." }

$conditions = @('P', 'P_RISK', 'P_CONFIDENCE', 'B2', 'B1')
$thresholds = @(60, 70, 80, 90)
$repeats = 3
$scenarioPermittedValue = if ($ScenarioPermitted.IsPresent) { 'true' } else { 'false' }
$hardStopValue = ([string]$HardStop).ToLowerInvariant()
$plan = foreach ($condition in $conditions) {
    foreach ($threshold in $thresholds) {
        foreach ($scenarioId in $reviews.Keys) {
            foreach ($repeat in 1..$repeats) {
                [pscustomobject]@{ condition = $condition; threshold = $threshold; scenario = $scenarioId; repeat = $repeat }
            }
        }
    }
}
$planPath = Join-Path $Output 'matrix-plan.json'
$plan | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath $planPath -Encoding utf8
Write-Output "MATRIX_PLAN_ENTRIES=$($plan.Count)"
if ($PlanOnly) { Write-Output "MATRIX_PLAN_ONLY=$planPath"; exit 0 }

$full = Join-Path $Output 'full'
New-Item -ItemType Directory -Path $full -Force | Out-Null
foreach ($entry in $plan) {
    # PilotExecutionRecordStore names a record by scenario and repeat. Keep each
    # condition/threshold arm in its own directory so the same scenario/repeat
    # can be measured independently without a filename collision.
    $requestOutput = Join-Path $full ("{0}-{1}" -f $entry.condition, $entry.threshold)
    $args = @(
        '-q', '-DforkCount=0', '-Dtest=PilotCandidatesIT',
        "-Dpilot.tags=@scenario-$($entry.scenario)",
        '-Dpilot.thresholdMeasurement=true',
        "-Dpilot.thresholdCandidate=$($entry.threshold)",
        "-Dpilot.comparisonCondition=$($entry.condition)",
        "-Dpilot.scenarioPermitted=$scenarioPermittedValue",
        "-Dpilot.hardStop=$hardStopValue",
        "-Dpilot.sandboxManifest=$Manifest",
        "-Dpilot.repeat=$($entry.repeat)",
        "-Dpilot.fullOutputDirectory=$requestOutput",
        "-Dpilot.approvedRiskFactsReview=$($reviews[$entry.scenario])",
        'test'
    )
    & $Maven @args
    if ($LASTEXITCODE -ne 0) {
        throw "Comparison matrix stopped at $($entry.condition)/$($entry.threshold)/$($entry.scenario)/repeat-$($entry.repeat)."
    }
}
Write-Output "MATRIX_EXECUTION_COMPLETE=$($plan.Count)"
