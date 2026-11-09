$ErrorActionPreference = 'Stop'

$ResearchRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$DefaultConfigPath = Join-Path $ResearchRoot 'framework\src\main\resources\framework.properties'
. (Join-Path $ResearchRoot 'execution-configuration.ps1')
$SelectedApplications = Get-SelectedResearchApplications -MasterConfigPath $DefaultConfigPath
$ApachePath = Join-Path $ResearchRoot 'runtime\xampp\apache\bin\httpd.exe'
$MySqlAdmin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe'
$NodePath = Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe'

if ($SelectedApplications -contains 'JUICE_SHOP') {
    Get-CimInstance Win32_Process -Filter "Name='node.exe'" |
        Where-Object ExecutablePath -eq $NodePath |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
}

if ($SelectedApplications -contains 'ORANGE_HRM') {
    Get-CimInstance Win32_Process -Filter "Name='httpd.exe'" |
        Where-Object ExecutablePath -eq $ApachePath |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force }

    if (Test-Path -LiteralPath $MySqlAdmin) {
        & $MySqlAdmin --host=127.0.0.1 --port=3306 --user=root shutdown 2>$null
    }
}

Write-Host "Selected research applications stopped: $($SelectedApplications -join ', ')"
