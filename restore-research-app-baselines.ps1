param(
    [Parameter(Mandatory)]
    [ValidateSet('Prepare', 'Restore')]
    [string]$Mode
)

$ErrorActionPreference = 'Stop'

$ResearchRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$MasterConfigPath = Join-Path $ResearchRoot 'framework\src\main\resources\framework.properties'
. (Join-Path $ResearchRoot 'execution-configuration.ps1')
$SelectedApplications = Get-SelectedResearchApplications -MasterConfigPath $MasterConfigPath

$Baselines = @{
    ORANGE_HRM = @{
        Directory = Join-Path $ResearchRoot 'applications\orangehrm-5.9'
        Tag = 'baseline-complete-orangehrm-5.9'
    }
    JUICE_SHOP = @{
        Directory = Join-Path $ResearchRoot 'applications\juice-shop-20.3.0'
        Tag = 'baseline-complete-juice-shop-20.3.0'
    }
}

function Get-BaselineCommit {
    param(
        [Parameter(Mandatory)] [string]$Repository,
        [Parameter(Mandatory)] [string]$Tag
    )

    $commit = (& git -C $Repository rev-parse "$Tag^{}").Trim()
    if ($LASTEXITCODE -ne 0) {
        throw "Baseline tag '$Tag' was not found in $Repository"
    }
    return $commit
}

function Test-RepositoryClean {
    param([Parameter(Mandatory)] [string]$Repository)

    $changes = @(& git -C $Repository status --porcelain)
    return $changes.Count -eq 0
}

foreach ($application in $SelectedApplications) {
    $baseline = $Baselines[$application]
    if ($null -eq $baseline -or -not (Test-Path -LiteralPath $baseline.Directory -PathType Container)) {
        throw "Baseline repository is unavailable for $application"
    }

    $expectedCommit = Get-BaselineCommit -Repository $baseline.Directory -Tag $baseline.Tag
    $currentCommit = (& git -C $baseline.Directory rev-parse HEAD).Trim()

    if ($Mode -eq 'Prepare') {
        # A baseline smoke run must never silently discard an active fault branch or local work.
        if ($currentCommit -ne $expectedCommit) {
            throw "$application is not at its clean baseline tag '$($baseline.Tag)'"
        }
        if (-not (Test-RepositoryClean -Repository $baseline.Directory)) {
            throw "$application has local changes; resolve them before a baseline smoke run"
        }
        Write-Host "$application is clean at $($baseline.Tag)"
        continue
    }

    # Restore is called only after this script's Prepare mode has protected user changes.
    & git -C $baseline.Directory reset --hard $baseline.Tag
    if ($LASTEXITCODE -ne 0) {
        throw "Unable to restore $application to $($baseline.Tag)"
    }
    if ($application -eq 'JUICE_SHOP') {
        # Juice Shop creates transient files only in these runtime directories during this suite.
        # Keep cleanup narrow so an unrelated untracked source file can never be deleted.
        & git -C $baseline.Directory clean -fd -- logs data
        if ($LASTEXITCODE -ne 0) {
            throw "Unable to remove Juice Shop run-created files"
        }
    }

    $restoredCommit = (& git -C $baseline.Directory rev-parse HEAD).Trim()
    if ($restoredCommit -ne $expectedCommit -or -not (Test-RepositoryClean -Repository $baseline.Directory)) {
        throw "$application restore verification failed"
    }
    Write-Host "$application restored and verified at $($baseline.Tag)"
}
