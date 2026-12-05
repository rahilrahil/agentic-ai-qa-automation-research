$ErrorActionPreference = 'Stop'
$ResearchRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$NodePath = Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe'

# Controlled environment variant: stop the local process serving the approved
# Juice Shop port. A previous launcher may have used the same pinned runtime
# through a different path, so filtering only by executable path leaves a stale
# listener that makes the next fault start silently skip its restart.
$listeners = Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue
foreach ($listener in $listeners) {
    if ($listener.OwningProcess -gt 0) {
        Stop-Process -Id $listener.OwningProcess -Force -ErrorAction SilentlyContinue
    }
}
Get-CimInstance Win32_Process -Filter "Name='node.exe'" |
    Where-Object ExecutablePath -eq $NodePath |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
for ($attempt = 0; $attempt -lt 20; $attempt++) {
    if (-not (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue)) { break }
    Start-Sleep -Milliseconds 250
}
if (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue) {
    throw 'Juice Shop port 3000 did not close after the controlled stop.'
}
