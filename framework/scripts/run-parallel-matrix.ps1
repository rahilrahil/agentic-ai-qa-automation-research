param(
    # Base output directory (relative to framework root). Two subdirectories are created:
    # <OutputDirectory>/orange  — OrangeHRM half (180 entries)
    # <OutputDirectory>/juice   — Juice Shop half (180 entries)
    [Parameter(Mandatory)]
    [string]$OutputDirectory,
    [Parameter(Mandatory)]
    [bool]$HardStop,
    [Parameter(Mandatory)]
    [switch]$ScenarioPermitted,
    [ValidateSet('development', 'pilot', 'held-out')]
    [string]$Dataset = 'pilot',
    [switch]$PlanOnly,
    # Resume both halves independently from their own checkpoint files.
    [switch]$Resume
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$Repo          = Split-Path -Parent $FrameworkRoot
$Jdk21         = Join-Path $Repo 'runtime\jdk-21'
$MatrixScript  = Join-Path $FrameworkRoot 'scripts\run-comparison-matrix.ps1'

# Each half gets its own subdirectory so checkpoints and result files never collide.
$OrangeRelDir = "$OutputDirectory/orange"
$JuiceRelDir  = "$OutputDirectory/juice"

Write-Output "PARALLEL_MATRIX_START"
Write-Output "PARALLEL_MATRIX_BASE=$([System.IO.Path]::GetFullPath((Join-Path $FrameworkRoot $OutputDirectory)))"
Write-Output "PARALLEL_MATRIX_HALVES: orange=180 juice=180 total=360"

# Start both research applications before launching parallel jobs. The first
# scenario in each half opens a browser immediately against the application's
# baseline URL. Without this warm-up call the application is not running when
# that baseline step fires, causing every entry to fail at the readiness gate.
Write-Output "PARALLEL_MATRIX_WARMUP: starting research applications..."
& (Join-Path $Repo 'start-research-apps.ps1')
Write-Output "PARALLEL_MATRIX_WARMUP: research applications are HTTP-ready"

# Serialise switches to booleans for ArgumentList passing (PS 5.1 cannot pass [switch] by reference).
$scenarioPermittedBool = $ScenarioPermitted.IsPresent
$planOnlyBool          = $PlanOnly.IsPresent
$resumeBool            = $Resume.IsPresent

$jobBlock = {
    param(
        [string]$frameworkRoot,
        [string]$jdk21,
        [string]$matrixScript,
        [string]$relativeOutputDir,
        [string]$reviewMap,
        [string]$dataset,
        [bool]$hardStop,
        [bool]$scenarioPermitted,
        [bool]$planOnly,
        [bool]$resume,
        [string]$mavenBuildDir = ''
    )
    $env:JAVA_HOME = $jdk21
    $env:PATH      = "$jdk21\bin;$env:PATH"
    $ErrorActionPreference = 'Stop'
    Set-Location $frameworkRoot

    $callArgs = @{
        OutputDirectory = $relativeOutputDir
        ReviewMap       = $reviewMap
        Dataset         = $dataset
        HardStop        = $hardStop
    }
    if ($scenarioPermitted) { $callArgs['ScenarioPermitted']   = $true }
    if ($planOnly)          { $callArgs['PlanOnly']            = $true }
    if ($resume)            { $callArgs['Resume']              = $true }
    if ($mavenBuildDir)     { $callArgs['MavenBuildDirectory'] = $mavenBuildDir }

    & $matrixScript @callArgs
}

$orangeJob = Start-Job -ScriptBlock $jobBlock -ArgumentList `
    $FrameworkRoot, $Jdk21, $MatrixScript, $OrangeRelDir,
    'config/comparison-review-map-180-orange.properties',
    $Dataset, $HardStop, $scenarioPermittedBool, $planOnlyBool, $resumeBool,
    'target-orange'

$juiceJob = Start-Job -ScriptBlock $jobBlock -ArgumentList `
    $FrameworkRoot, $Jdk21, $MatrixScript, $JuiceRelDir,
    'config/comparison-review-map-180-juice.properties',
    $Dataset, $HardStop, $scenarioPermittedBool, $planOnlyBool, $resumeBool,
    'target-juice'

Write-Output "PARALLEL_MATRIX_JOBS_STARTED: orange_job=$($orangeJob.Id) juice_job=$($juiceJob.Id)"

# Poll both jobs every 5 seconds and stream their output with [ORANGE]/[JUICE] prefixes.
# Receive-Job without -Keep drains each batch so lines are never duplicated.
$terminalStates = @('Completed', 'Failed', 'Stopped', 'Suspended', 'Disconnected')
while ($orangeJob.State -notin $terminalStates -or $juiceJob.State -notin $terminalStates) {
    foreach ($line in (Receive-Job $orangeJob)) { Write-Output "[ORANGE] $line" }
    foreach ($line in (Receive-Job $juiceJob))  { Write-Output "[JUICE]  $line" }
    Start-Sleep -Seconds 5
}

# Final drain after both jobs have finished.
foreach ($line in (Receive-Job $orangeJob)) { Write-Output "[ORANGE] $line" }
foreach ($line in (Receive-Job $juiceJob))  { Write-Output "[JUICE]  $line" }

$orangeOk = $orangeJob.State -eq 'Completed'
$juiceOk  = $juiceJob.State -eq 'Completed'

Write-Output "PARALLEL_MATRIX_DONE: orange=$($orangeJob.State) juice=$($juiceJob.State)"
Remove-Job $orangeJob, $juiceJob -Force

if (-not $orangeOk -and -not $juiceOk) {
    throw "Both matrix halves failed."
}
if (-not $orangeOk) {
    throw "OrangeHRM matrix half failed (Juice Shop completed)."
}
if (-not $juiceOk) {
    throw "Juice Shop matrix half failed (OrangeHRM completed)."
}

Write-Output "PARALLEL_MATRIX_COMPLETE: 360 entries across two concurrent halves."
