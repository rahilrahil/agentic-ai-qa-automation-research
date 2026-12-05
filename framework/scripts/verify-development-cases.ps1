param(
    [switch]$SkipTests
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$ResearchRoot = Split-Path -Parent $FrameworkRoot

# This command verifies only committed development artefacts. It never activates
# a fault, changes application data, or exposes ground truth to the agent.
$sourceFaults = @(
    @{ App = 'orangehrm-5.9'; Id = 'ORANGE-LOCATOR-EMPLOYEE-LIST-001' },
    @{ App = 'orangehrm-5.9'; Id = 'ORANGE-TIMING-LOGIN-001' },
    @{ App = 'orangehrm-5.9'; Id = 'ORANGE-REGRESSION-EMPLOYEE-LIST-001' },
    @{ App = 'orangehrm-5.9'; Id = 'ORANGE-REGRESSION-DASHBOARD-001' },
    @{ App = 'juice-shop-20.3.0'; Id = 'JUICE-LOCATOR-SEARCH-APPLE-001' },
    @{ App = 'juice-shop-20.3.0'; Id = 'JUICE-TIMING-SEARCH-APPLE-001' },
    @{ App = 'juice-shop-20.3.0'; Id = 'JUICE-REGRESSION-SEARCH-APPLE-001' },
    @{ App = 'juice-shop-20.3.0'; Id = 'JUICE-REGRESSION-SEARCH-BANANA-001' }
)

foreach ($fault in $sourceFaults) {
    $appRoot = Join-Path $ResearchRoot "applications\$($fault.App)"
    $patchPath = Join-Path $FrameworkRoot "faults\$($fault.Id).patch"
    if (-not (Test-Path -LiteralPath $patchPath)) {
        throw "Missing committed development patch: $patchPath"
    }
    & git -C $appRoot apply --check --recount --unidiff-zero --ignore-whitespace $patchPath
    if ($LASTEXITCODE -ne 0) {
        throw "Development patch does not apply cleanly to the application baseline: $($fault.Id)"
    }
    Write-Output "PATCH_OK $($fault.Id)"
}

foreach ($scriptName in @('stop-orangehrm-service.ps1', 'stop-juice-shop-service.ps1', 'verify-service-unavailable.ps1', 'start-faulted-research-app.ps1')) {
    if (-not (Test-Path -LiteralPath (Join-Path $FrameworkRoot "scripts\faults\$scriptName"))) {
        throw "Missing controlled environment script: $scriptName"
    }
}

if (-not $SkipTests) {
    & mvn -q -f (Join-Path $FrameworkRoot 'pom.xml') test
    if ($LASTEXITCODE -ne 0) { throw 'Framework development verification tests failed.' }
}

Write-Output 'DEVELOPMENT_CASE_VERIFICATION_PASSED'
