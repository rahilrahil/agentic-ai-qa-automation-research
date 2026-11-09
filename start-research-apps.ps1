$ErrorActionPreference = 'Stop'

$ResearchRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$DefaultConfigPath = Join-Path $ResearchRoot 'framework\src\main\resources\framework.properties'
. (Join-Path $ResearchRoot 'execution-configuration.ps1')
$SelectedApplications = Get-SelectedResearchApplications -MasterConfigPath $DefaultConfigPath
$LogDirectory = Join-Path $ResearchRoot 'logs'
New-Item -ItemType Directory -Path $LogDirectory -Force | Out-Null

function Test-ResearchPort {
    param([int]$Port)

    $Client = [System.Net.Sockets.TcpClient]::new()
    try {
        $Result = $Client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (-not $Result.AsyncWaitHandle.WaitOne(750)) {
            return $false
        }
        $Client.EndConnect($Result)
        return $true
    }
    catch {
        return $false
    }
    finally {
        $Client.Dispose()
    }
}

if ($SelectedApplications -contains 'ORANGE_HRM' -and -not (Test-ResearchPort 3306)) {
    $MySqlRoot = Join-Path $ResearchRoot 'runtime\xampp'
    Start-Process -FilePath (Join-Path $MySqlRoot 'mysql\bin\mysqld.exe') `
        -ArgumentList '--defaults-file=mysql\bin\my.ini', '--standalone' `
        -WorkingDirectory $MySqlRoot `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'mysql.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'mysql.err.log') | Out-Null
}

if ($SelectedApplications -contains 'ORANGE_HRM' -and -not (Test-ResearchPort 8080)) {
    $ApacheBin = Join-Path $ResearchRoot 'runtime\xampp\apache\bin'
    Start-Process -FilePath (Join-Path $ApacheBin 'httpd.exe') `
        -WorkingDirectory $ApacheBin `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'apache.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'apache.err.log') | Out-Null
}

if ($SelectedApplications -contains 'JUICE_SHOP' -and -not (Test-ResearchPort 3000)) {
    Start-Process -FilePath (Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe') `
        -ArgumentList 'build\app.js' `
        -WorkingDirectory (Join-Path $ResearchRoot 'applications\juice-shop-20.3.0') `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'juice-shop.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'juice-shop.err.log') | Out-Null
}

Write-Host "Selected research applications: $($SelectedApplications -join ', ')"
if ($SelectedApplications -contains 'ORANGE_HRM') { Write-Host '  OrangeHRM: http://localhost:8080/orangehrm/' }
if ($SelectedApplications -contains 'JUICE_SHOP') { Write-Host '  Juice Shop: http://localhost:3000/' }
