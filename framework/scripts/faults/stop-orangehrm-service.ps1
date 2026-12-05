$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$ApachePath = Join-Path $ResearchRoot 'runtime\xampp\apache\bin\httpd.exe'
$MySqlAdmin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe'

# Controlled environment variant: stop only the pinned local OrangeHRM services.
Get-CimInstance Win32_Process -Filter "Name='httpd.exe'" |
    Where-Object ExecutablePath -eq $ApachePath |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
if ((Test-Path -LiteralPath $MySqlAdmin) -and (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue)) {
    & $MySqlAdmin --host=127.0.0.1 --port=3306 --user=root shutdown 2>$null
}

# The reset boundary must also clean a pinned mysqld process that failed before
# opening port 3306.  Leaving that process alive can keep InnoDB files locked
# and make the next startup race with a second mysqld instance.
Get-CimInstance Win32_Process -Filter "Name='mysqld.exe'" |
    Where-Object ExecutablePath -eq (Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqld.exe') |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }

for ($attempt = 0; $attempt -lt 20; $attempt++) {
    $httpdUp = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
    $mysqlUp = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue
    $mysqlProcesses = Get-CimInstance Win32_Process -Filter "Name='mysqld.exe'" |
        Where-Object ExecutablePath -eq (Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqld.exe')
    if (-not $httpdUp -and -not $mysqlUp -and -not $mysqlProcesses) { break }
    Start-Sleep -Milliseconds 250
}
