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
    # PowerShell 5.1 promotes native-command stderr to a terminating NativeCommandError
    # when $ErrorActionPreference = 'Stop'. Wrap in try/catch so a failed check
    # (patch already applied) uses $LASTEXITCODE rather than throwing NativeCommandError
    # with an uninformative message.
    $activateCheck = -1
    try {
        & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --check $PatchPath 2>$null
        $activateCheck = $LASTEXITCODE
    } catch {
        $activateCheck = if ($LASTEXITCODE -ne 0) { $LASTEXITCODE } else { -1 }
    }
    if ($activateCheck -ne 0) { throw "Cannot apply $FaultId to the clean application baseline." }
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero $PatchPath
    if ($LASTEXITCODE -ne 0) { throw "Activation failed for $FaultId." }
    Write-Output "$FaultId activated. Restart/rebuild the affected application before running its scenario."
    exit 0
}

# Check whether the fault patch is currently applied before reversing. If it was
# never applied (e.g. activation failed before git apply ran, or a previous reset
# already cleaned the file), reverse-applying would fail and the cleanup path would
# skip restart, leaving every subsequent baseline step without a running application.
# Treat "not applied" as an already-clean state: restore from HEAD and exit cleanly.
# PowerShell 5.1 with $ErrorActionPreference='Stop' promotes native-command stderr to
# a terminating NativeCommandError before $LASTEXITCODE can be tested. Wrap in
# try/catch so the idempotent-reset path always runs on a failed --reverse --check.
$reverseCheck = -1
try {
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse --check $PatchPath 2>$null
    $reverseCheck = $LASTEXITCODE
} catch {
    $reverseCheck = if ($LASTEXITCODE -ne 0) { $LASTEXITCODE } else { -1 }
}
if ($reverseCheck -ne 0) {
    & git -C $ApplicationRoot restore --source=HEAD -- $SourcePath
    Write-Output "$FaultId was not in activated state; source file restored from HEAD (idempotent reset)."
    exit 0
}
& git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse $PatchPath
if ($LASTEXITCODE -ne 0) { throw "Reset failed for $FaultId." }
& git -C $ApplicationRoot restore --source=HEAD -- $SourcePath
if ($LASTEXITCODE -ne 0) { throw "Baseline restore failed after resetting $FaultId." }
Write-Output "$FaultId reset to the application baseline. Restart/rebuild and run baseline smoke before the next case."
