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
    [switch]$PlanOnly,
    # Resume a previous run: skip entries already recorded in the checkpoint file
    # inside the output directory. The output directory is not required to be empty.
    [switch]$Resume,
    # Optional Maven build-directory override. When set, each Maven invocation uses
    # -Dproject.build.directory=<value> so two concurrent halves never write to the
    # same target/surefire-reports/TEST-PilotCandidatesIT.xml file. Without this,
    # entry 2 onwards hangs on a Windows exclusive-lock once incremental compilation
    # is skipped and both jobs reach the Surefire write simultaneously.
    [string]$MavenBuildDirectory = '',
    # Continue after an entry failure independently of the safety hard-stop setting.
    [switch]$ContinueOnEntryFailure,
    # Required for live execution of the 360-entry research matrix after explicit
    # user approval. Plan-only validation never requires this switch.
    [switch]$ResearchMatrixApproved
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
if ((Split-Path -Leaf $Map) -eq 'comparison-review-map-360.properties' -and
        -not $PlanOnly -and -not $ResearchMatrixApproved) {
    throw 'Live 360-entry research execution is blocked until the user explicitly approves the scenario set and matrix launch. Plan-only validation is allowed.'
}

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
if ($Resume) {
    if (-not (Test-Path -LiteralPath $Output -PathType Container)) {
        throw "Cannot resume: output directory does not exist: $Output"
    }
} elseif (Test-Path -LiteralPath $Output) {
    $entries = Get-ChildItem -LiteralPath $Output -Force
    if ($entries.Count -gt 0) { throw "Comparison output must be new or empty: $Output" }
} else {
    New-Item -ItemType Directory -Path $Output -Force | Out-Null
}

$reviews = [ordered]@{}
$approvedReviewSets = @{
    'risk.fact.targetAmbiguity' = @('SINGLE_INTENT_MATCH', 'ONE_LEADING_PLAUSIBLE', 'MULTIPLE_PLAUSIBLE')
    'risk.fact.evidenceConflict' = @('SOURCES_AGREE', 'INCOMPLETE_NOT_CONTRADICTORY', 'SOURCES_CONFLICT')
    'risk.fact.actionImpact' = @('READ_ONLY_IDEMPOTENT_RESETTABLE', 'STATE_CHANGING_REVERSIBLE', 'IRREVERSIBLE_OR_NOT_RESETTABLE')
    'risk.fact.sideEffectSignal' = @('EXPECTED_INTACT', 'CONCERN', 'DIRECT_WRONG_BEHAVIOR_OR_SIDE_EFFECT')
}
function Read-ReviewProperties([string]$Path) {
    $properties = @{}
    foreach ($line in Get-Content -LiteralPath $Path) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
        $parts = $trimmed.Split('=', 2)
        if ($parts.Count -ne 2 -or [string]::IsNullOrWhiteSpace($parts[0])) {
            throw "Invalid approved risk-review property in $Path : $line"
        }
        $properties[$parts[0].Trim()] = $parts[1].Trim()
    }
    return $properties
}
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
    $reviewProperties = Read-ReviewProperties $review
    if ($reviewProperties['review.status'] -ne 'APPROVED' -or
            [string]::IsNullOrWhiteSpace($reviewProperties['reviewer']) -or
            [string]::IsNullOrWhiteSpace($reviewProperties['reviewedAt'])) {
        throw "Risk review is not approved or lacks reviewer metadata for $scenarioId : $review"
    }
    foreach ($factKey in $approvedReviewSets.Keys) {
        $factValue = $reviewProperties[$factKey]
        if ($factValue -notin $approvedReviewSets[$factKey]) {
            throw "Risk fact '$factKey' is absent or invalid for $scenarioId : $review"
        }
    }
    $evidenceDirectory = Split-Path -Parent $review
    foreach ($factor in @('TARGET_AMBIGUITY', 'EVIDENCE_CONFLICT', 'ACTION_IMPACT_OR_REVERSIBILITY', 'REGRESSION_OR_SIDE_EFFECT_SIGNAL')) {
        $source = $reviewProperties["risk.fact.source.$factor"]
        if ([string]::IsNullOrWhiteSpace($source) -or $source -match '(?i)oracle|ground_truth|fault-id') {
            throw "Risk evidence source is missing or prohibited for $scenarioId / $factor"
        }
        $sourcePath = [System.IO.Path]::GetFullPath((Join-Path $evidenceDirectory $source))
        $relativeSourcePath = [System.IO.Path]::GetRelativePath($evidenceDirectory, $sourcePath)
        $sourceEscapesEvidenceDirectory = $relativeSourcePath -eq '..' -or
                $relativeSourcePath.StartsWith('..\', [StringComparison]::Ordinal) -or
                $relativeSourcePath.StartsWith('../', [StringComparison]::Ordinal)
        if ([System.IO.Path]::IsPathRooted($source) -or $sourceEscapesEvidenceDirectory -or
                -not (Test-Path -LiteralPath $sourcePath -PathType Leaf)) {
            throw "Risk evidence source file is outside the review directory or missing for $scenarioId / $factor : $source"
        }
    }
    $reviews[$scenarioId] = $review
}
if ($reviews.Count -lt 1) { throw "Review map must contain at least one scenario; review map contains $($reviews.Count)." }
if ((Split-Path -Leaf $Map) -eq 'comparison-review-map-360.properties') {
    $approvedMatrixScenarios = @(
        'PILOT-JUICESHOP-LOCATOR-SEARCH-APPLE-001',
        'PILOT-JUICESHOP-TIMING-SEARCH-APPLE-001',
        'PILOT-JUICESHOP-REGRESSION-SEARCH-APPLE-001',
        'PILOT-PETCLINIC-LOCATOR-OWNER-SEARCH-001',
        'PILOT-PETCLINIC-ENVIRONMENT-SERVICE-001',
        'PILOT-PETCLINIC-REGRESSION-OWNER-SEARCH-001'
    )
    if (@(Compare-Object ($reviews.Keys | Sort-Object) ($approvedMatrixScenarios | Sort-Object)).Count -gt 0) {
        throw "The 360-entry map must use the approved Juice Shop + PetClinic scenario set. Found: $($reviews.Keys -join ', ')"
    }
    $selectedCategories = @($reviews.Keys | ForEach-Object {
        if ($_ -match 'LOCATOR') { 'LOCATOR_DRIFT' }
        elseif ($_ -match 'TIMING') { 'TIMING' }
        elseif ($_ -match 'ENVIRONMENT') { 'ENVIRONMENT_FAILURE' }
        elseif ($_ -match 'REGRESSION') { 'GENUINE_REGRESSION' }
    } | Sort-Object -Unique)
    if ($selectedCategories.Count -ne 4) {
        throw "The six-case proposal must represent all four controlled failure categories; found: $($selectedCategories -join ', ')"
    }
}

$conditions = @('P', 'P_RISK', 'P_CONFIDENCE', 'B2', 'B1')
$thresholds = @(60, 70, 80, 90)
$repeats = 3
$scenarioPermittedValue = if ($ScenarioPermitted.IsPresent) { 'true' } else { 'false' }
$hardStopValue = ([string]$HardStop).ToLowerInvariant()
$continueOnEntryFailure = $ContinueOnEntryFailure.IsPresent
Write-Output "MATRIX_CONTINUE_ON_ENTRY_FAILURE=$($continueOnEntryFailure.ToString().ToLowerInvariant())"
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

# Checkpoint: one line per successfully-completed entry (condition|threshold|scenario|repeat).
# On -Resume, entries already in the checkpoint are skipped so the matrix continues
# from where it was interrupted without re-running work that passed.
$checkpointPath = Join-Path $Output 'matrix-checkpoint.txt'
$completed = @{}
if ($Resume -and (Test-Path -LiteralPath $checkpointPath)) {
    foreach ($line in Get-Content -LiteralPath $checkpointPath -Encoding utf8) {
        $key = $line.Trim()
        if ($key) { $completed[$key] = $true }
    }
    Write-Output "MATRIX_RESUME: $($completed.Count) entries already in checkpoint, skipping them"
}

$full = Join-Path $Output 'full'
New-Item -ItemType Directory -Path $full -Force | Out-Null
foreach ($entry in $plan) {
    $checkpointKey = "$($entry.condition)|$($entry.threshold)|$($entry.scenario)|$($entry.repeat)"
    if ($completed.ContainsKey($checkpointKey)) {
        Write-Output "MATRIX_SKIP (checkpoint): $($entry.condition)/$($entry.threshold)/$($entry.scenario)/repeat-$($entry.repeat)"
        continue
    }
    # PilotExecutionRecordStore names a record by scenario and repeat. Keep each
    # condition/threshold arm in its own directory so the same scenario/repeat
    # can be measured independently without a filename collision.
    $requestOutput = Join-Path $full ("{0}-{1}" -f $entry.condition, $entry.threshold)
    $applicationSelection = if ($entry.scenario.StartsWith('PILOT-ORANGEHRM-')) {
        'ORANGE_HRM'
    } elseif ($entry.scenario.StartsWith('PILOT-JUICESHOP-')) {
        'JUICE_SHOP'
    } elseif ($entry.scenario.StartsWith('PILOT-PETCLINIC-')) {
        'SPRING_PET_CLINIC'
    } else {
        throw "The matrix has no service lifecycle mapping for scenario $($entry.scenario)."
    }
    # Keep Java configuration and PowerShell server lifecycle on the same single-app selection.
    $previousEntrySelection = $env:RESEARCH_APPLICATIONS
    $env:RESEARCH_APPLICATIONS = $applicationSelection
    # Use $mavenArgs, not $args: $args is a PowerShell automatic variable for
    # unbound positional parameters and @args always splats that automatic
    # variable, so reassigning $args never reaches the & call.
    $mavenArgs = @(
        '-q', '-DforkCount=0', '-Dtest=PilotCandidatesIT',
        "-Dpilot.tags=@scenario-$($entry.scenario)",
        '-Dpilot.thresholdMeasurement=true',
        "-Dpilot.thresholdCandidate=$($entry.threshold)",
        "-Dpilot.comparisonCondition=$($entry.condition)",
        "-Dpilot.scenarioPermitted=$scenarioPermittedValue",
        "-Dpilot.hardStop=$hardStopValue",
        "-Dpilot.sandboxManifest=$Manifest",
        "-Dpilot.repeat=$($entry.repeat)",
        "-Dpilot.dataset=$Dataset",
        "-Dpilot.fullOutputDirectory=$requestOutput",
        "-Dpilot.approvedRiskFactsReview=$($reviews[$entry.scenario])"
    )
    if ($MavenBuildDirectory) {
        $mavenArgs += "-Dproject.build.directory=$MavenBuildDirectory"
        # Surefire caches its reportsDirectory from the POM before the command-line
        # -Dproject.build.directory override is applied, so both parallel jobs still
        # write to target/surefire-reports/TEST-PilotCandidatesIT.xml and contend on
        # a Windows exclusive lock from the second entry onwards. Set the surefire
        # property explicitly so each job writes to its own reports directory.
        $mavenArgs += "-Dsurefire.reportsDirectory=$(Join-Path $MavenBuildDirectory 'surefire-reports')"
    }
    $mavenArgs += 'test'
    # Run Maven from the framework directory so relative paths in the JVM
    # (config/framework.local.properties, result paths) resolve correctly.
    Push-Location $FrameworkRoot
    try { & $Maven @mavenArgs } finally {
        Pop-Location
        $env:RESEARCH_APPLICATIONS = $previousEntrySelection
    }
    if ($LASTEXITCODE -ne 0) {
        if (-not $continueOnEntryFailure) {
            throw "Comparison matrix stopped at $($entry.condition)/$($entry.threshold)/$($entry.scenario)/repeat-$($entry.repeat)."
        } else {
            Write-Warning "Entry failed; continuing as requested: $($entry.condition)/$($entry.threshold)/$($entry.scenario)/repeat-$($entry.repeat)"
        }
    } else {
        # Record only passing entries so interrupted runs can be resumed and
        # failed entries are automatically retried on the next -Resume invocation.
        # Pipeline input ($checkpointKey | Add-Content) deadlocks in PS 5.1 when the
        # script runs inside an outer pipeline (launch-orange-matrix.ps1 | Tee-Object).
        # Pass the value directly via -Value to avoid the nested-pipeline synchronisation hang.
        Add-Content -LiteralPath $checkpointPath -Value $checkpointKey -Encoding utf8
    }
}
Write-Output "MATRIX_EXECUTION_COMPLETE=$($plan.Count)"
