$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$ApachePath = Join-Path $ResearchRoot 'runtime\xampp\apache\bin\httpd.exe'
$MySqlAdmin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe'

# Controlled environment variant: stop only the pinned local OrangeHRM services.
Get-CimInstance Win32_Process -Filter "Name='httpd.exe'" |
    Where-Object ExecutablePath -eq $ApachePath |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
if (Test-Path -LiteralPath $MySqlAdmin) {
    & $MySqlAdmin --host=127.0.0.1 --port=3306 --user=root shutdown 2>$null
}
