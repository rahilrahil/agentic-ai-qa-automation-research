param(
    [Parameter(Mandatory)]
    [ValidateSet('Activate', 'Reset')]
    [string]$Mode
)

$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ApplicationRoot = Join-Path $ResearchRoot 'applications\juice-shop-20.3.0'
$PatchPath = Join-Path $FrameworkRoot 'faults\JUICE-LOCATOR-SEARCH-APPLE-001.patch'
$RelativeSourcePath = 'frontend\src\app\mat-search-bar\mat-search-bar.component.html'
$SourcePath = Join-Path $ApplicationRoot $RelativeSourcePath

if (-not (Test-Path -LiteralPath $PatchPath)) {
    throw "Fault patch was not found: $PatchPath"
}

if ($Mode -eq 'Activate') {
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --check $PatchPath
    if ($LASTEXITCODE -ne 0) {
        throw 'Fault patch cannot be applied to the clean Juice Shop source baseline.'
    }
    & git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero $PatchPath
    if ($LASTEXITCODE -ne 0) {
        throw 'Fault patch activation failed.'
    }
    if (-not ((Get-Content -LiteralPath $SourcePath -Raw) -match 'aria-label="Open product search"')) {
        throw 'Activation verification failed: the controlled locator change is absent.'
    }
    Write-Output 'JUICE-LOCATOR-SEARCH-APPLE-001 activated; restart Juice Shop before the scenario.'
    exit 0
}

& git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse --check $PatchPath
if ($LASTEXITCODE -ne 0) {
    throw 'Fault patch cannot be reversed; the application source is not in the expected activated state.'
}
& git -C $ApplicationRoot apply --ignore-whitespace --recount --unidiff-zero --reverse $PatchPath
if ($LASTEXITCODE -ne 0) {
    throw 'Fault patch reset failed.'
}
# The application source is restored byte-for-byte from the complete baseline so
# the patch lifecycle cannot leave a line-ending-only change behind.
& git -C $ApplicationRoot restore --source=HEAD -- $RelativeSourcePath
if ($LASTEXITCODE -ne 0) {
    throw 'Reset could not restore the source file from the complete baseline.'
}
if (-not ((Get-Content -LiteralPath $SourcePath -Raw) -match 'aria-label="Open search"')) {
    throw 'Reset verification failed: the clean source locator was not restored.'
}
Write-Output 'JUICE-LOCATOR-SEARCH-APPLE-001 reset; restart Juice Shop and run baseline smoke before the next case.'
