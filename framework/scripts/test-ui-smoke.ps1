param(
    [switch]$KeepServersRunning,
    [ValidateRange(1, 120)]
    [int]$StartupTimeoutSeconds = 30
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$DefaultConfigPath = Join-Path $FrameworkRoot 'src\main\resources\framework.properties'
. (Join-Path $ResearchRoot 'execution-configuration.ps1')
$SelectedApplications = Get-SelectedResearchApplications -MasterConfigPath $DefaultConfigPath
$env:JAVA_HOME = Join-Path $ResearchRoot 'runtime\jdk-21'
$Maven = Join-Path $ResearchRoot 'runtime\maven-3.9.16\bin\mvn.cmd'
$StartApplications = Join-Path $ResearchRoot 'start-research-apps.ps1'
$StopApplications = Join-Path $ResearchRoot 'stop-research-apps.ps1'
$RestoreBaselines = Join-Path $ResearchRoot 'restore-research-app-baselines.ps1'

function Wait-ResearchUrl {
    param(
        [Parameter(Mandatory)] [string]$Name,
        [Parameter(Mandatory)] [string]$Url
    )

    $Deadline = [DateTime]::UtcNow.AddSeconds($StartupTimeoutSeconds)
    do {
        try {
            # OrangeHRM's PHP cold request can take over two seconds even when healthy.
            $Response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 10
            if ($Response.StatusCode -ge 200 -and $Response.StatusCode -lt 500) {
                return
            }
        }
        catch {
            # A refused connection is normal while the local process is still starting.
        }
        Start-Sleep -Seconds 1
    } while ([DateTime]::UtcNow -lt $Deadline)

    throw "$Name did not become ready within $StartupTimeoutSeconds seconds: $Url"
}

try {
    # Refuse to run against an active fault or uncommitted application change. This is a baseline suite.
    & $RestoreBaselines -Mode Prepare
    # Smoke tests own the local service lifecycle so a stale server cannot hide a startup problem.
    & $StartApplications
    if ($SelectedApplications -contains 'ORANGE_HRM') {
        Wait-ResearchUrl -Name 'OrangeHRM' -Url 'http://localhost:8080/orangehrm/web/index.php/auth/login'
    }
    if ($SelectedApplications -contains 'JUICE_SHOP') {
        Wait-ResearchUrl -Name 'Juice Shop' -Url 'http://localhost:3000/'
    }
    & $Maven --file (Join-Path $FrameworkRoot 'pom.xml') verify -Pui-smoke
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
finally {
    if (-not $KeepServersRunning) {
        & $StopApplications
        # Application startup can create local data and logs; restore the verified clean baseline afterward.
        & $RestoreBaselines -Mode Restore
    }
}

