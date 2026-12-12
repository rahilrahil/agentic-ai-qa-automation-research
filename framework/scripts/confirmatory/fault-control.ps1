<#
.SYNOPSIS
  Single entry point used by ScriptFaultController to control faults in the confirmatory study.
.DESCRIPTION
  -Command Activate   -FaultId <id>   make the fault active (idempotent) and print endpoints
  -Command ResetState -FaultId <id>   restart the app with the SAME fault active and seeded data restored
  -Command Baseline   -App <juice|petclinic>  remove every fault, restore the verified baseline build
  The last stdout line MUST be one JSON object: {"browserBaseUrl":"...","directBaseUrl":"..."}.
  The fault id is a process-local control; it must never be written into browser-visible output.
  Only PetClinic is implemented as a script (petclinic/fault-control-petclinic.ps1). Juice Shop faults are
  controlled in Java (JuiceShopFaultController, routed by StudyFaultController) because the antivirus blocked
  the earlier Juice PowerShell implementation when the harness launched it.
#>
param(
    [Parameter(Mandatory)][ValidateSet('Activate', 'ResetState', 'Baseline')][string]$Command,
    [string]$FaultId = '',
    [ValidateSet('', 'juice', 'petclinic')][string]$App = ''
)
$ErrorActionPreference = 'Stop'
if ($Command -ne 'Baseline') {
    if ($FaultId -match '^JS-') { $App = 'juice' }
    elseif ($FaultId -match '^PC-') { $App = 'petclinic' }
    else { throw "Unknown confirmatory fault id: $FaultId" }
}
if (-not $App) { throw 'Baseline requires -App' }
if ($App -eq 'juice') { throw 'Juice Shop faults are controlled by JuiceShopFaultController (Java), not by this script.' }
$impl = Join-Path $PSScriptRoot "$App\fault-control-$App.ps1"
if (-not (Test-Path -LiteralPath $impl)) { throw "Fault control for '$App' is not implemented: $impl" }
& $impl -Command $Command -FaultId $FaultId
if ($LASTEXITCODE -ne 0 -and $null -ne $LASTEXITCODE) { exit $LASTEXITCODE }
