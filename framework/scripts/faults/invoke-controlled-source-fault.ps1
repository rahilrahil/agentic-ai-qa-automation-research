param(
    [Parameter(Mandatory)]
    [ValidateSet('Activate', 'Reset')]
    [string]$Mode,
    [Parameter(Mandatory)]
    [ValidateSet(
        'JUICE-TIMING-SEARCH-APPLE-001',
        'JUICE-REGRESSION-SEARCH-APPLE-001',
        'JUICE-REGRESSION-SEARCH-BANANA-001',
        'ORANGE-LOCATOR-EMPLOYEE-LIST-001',
        'ORANGE-TIMING-LOGIN-001',
        'ORANGE-REGRESSION-EMPLOYEE-LIST-001',
        'ORANGE-REGRESSION-DASHBOARD-001')]
    [string]$FaultId
)

$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$juiceIds = @(
    'JUICE-TIMING-SEARCH-APPLE-001',
    'JUICE-REGRESSION-SEARCH-APPLE-001',
    'JUICE-REGRESSION-SEARCH-BANANA-001')
$ApplicationName = if ($juiceIds -contains $FaultId) { 'juice-shop-20.3.0' } else { 'orangehrm-5.9' }
$ApplicationRoot = Join-Path $ResearchRoot "applications\$ApplicationName"
$PatchPath = Join-Path $FrameworkRoot "faults\$FaultId.patch"
$SourcePath = switch ($FaultId) {
    'JUICE-TIMING-SEARCH-APPLE-001' { 'routes\search.ts' }
    'JUICE-REGRESSION-SEARCH-APPLE-001' { 'frontend\src\app\search-result\search-result.component.ts' }
    'JUICE-REGRESSION-SEARCH-BANANA-001' { 'frontend\src\app\search-result\search-result.component.ts' }
    'ORANGE-LOCATOR-EMPLOYEE-LIST-001' { 'src\client\src\orangehrmPimPlugin\pages\employee\Employee.vue' }
    'ORANGE-TIMING-LOGIN-001' { 'web\index.php' }
    'ORANGE-REGRESSION-EMPLOYEE-LIST-001' { 'src\plugins\orangehrmPimPlugin\Api\EmployeeAPI.php' }
    'ORANGE-REGRESSION-DASHBOARD-001' { 'src\plugins\orangehrmDashboardPlugin\Api\EmployeeActionSummaryAPI.php' }
}

if (-not (Test-Path -LiteralPath $PatchPath)) {
    throw "Fault patch was not found: $PatchPath"
}

if ($Mode -eq 'Activate') {
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --check $PatchPath
    if ($LASTEXITCODE -ne 0) { throw "Cannot apply $FaultId to the clean application baseline." }
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero $PatchPath
    if ($LASTEXITCODE -ne 0) { throw "Activation failed for $FaultId." }
    Write-Output "$FaultId activated. Restart/rebuild the affected application before running its scenario."
    exit 0
}

& git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse --check $PatchPath
if ($LASTEXITCODE -ne 0) { throw "Cannot reset $FaultId because the expected activated source is not present." }
& git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse $PatchPath
if ($LASTEXITCODE -ne 0) { throw "Reset failed for $FaultId." }
& git -C $ApplicationRoot restore --source=HEAD -- $SourcePath
if ($LASTEXITCODE -ne 0) { throw "Baseline restore failed after resetting $FaultId." }
Write-Output "$FaultId reset to the application baseline. Restart/rebuild and run baseline smoke before the next case."
