$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$NodePath = Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe'

# Controlled environment variant: stop only the pinned local Juice Shop process.
Get-CimInstance Win32_Process -Filter "Name='node.exe'" |
    Where-Object ExecutablePath -eq $NodePath |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
