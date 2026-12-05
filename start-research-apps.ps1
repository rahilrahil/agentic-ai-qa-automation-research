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

function Wait-ResearchPort {
    param([int]$Port)
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if (Test-ResearchPort $Port) { return }
        Start-Sleep -Seconds 1
    }
    throw "Research application did not become ready on port $Port."
}

function Test-ResearchDatabase {
    param([string]$MysqlAdmin)

    if (-not (Test-Path -LiteralPath $MysqlAdmin)) { return $false }
    $Password = if ($env:ORANGEHRM_DB_ROOT_PASSWORD) { $env:ORANGEHRM_DB_ROOT_PASSWORD } else { '' }
    & $MysqlAdmin --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" ping --silent *> $null
    if ($LASTEXITCODE -ne 0) { return $false }
    $MysqlClient = Join-Path (Split-Path -Parent $MysqlAdmin) 'mysql.exe'
    & $MysqlClient --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" `
        --batch --skip-column-names --execute 'SELECT COUNT(*) FROM orangehrm_research.hs_hr_employee' *> $null
    return ($LASTEXITCODE -eq 0)
}

function Wait-ResearchDatabase {
    param([string]$MysqlAdmin)

    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if (Test-ResearchDatabase $MysqlAdmin) { return }
        Start-Sleep -Seconds 1
    }
    throw 'MariaDB did not pass mysqladmin ping after startup.'
}

if ($SelectedApplications -contains 'ORANGE_HRM' -and -not (Test-ResearchPort 3306)) {
    $MySqlRoot = Join-Path $ResearchRoot 'runtime\xampp'
    $RecoveryDataDirectory = Join-Path $MySqlRoot 'mysql\data-recovery-20261204'
    $DataDirectory = if ($env:ORANGEHRM_MYSQL_DATA_DIRECTORY) {
        $env:ORANGEHRM_MYSQL_DATA_DIRECTORY
    } elseif (Test-Path -LiteralPath $RecoveryDataDirectory -PathType Container) {
        # The original XAMPP data directory has a verified InnoDB corruption
        # record. Use the imported, checksum-identified recovery baseline.
        $RecoveryDataDirectory
    } else {
        Join-Path $MySqlRoot 'mysql\data'
    }
    $DefaultsFile = if ($DataDirectory -eq $RecoveryDataDirectory) {
        'mysql\bin\my-research-recovery.ini'
    } else {
        'mysql\bin\my.ini'
    }
    Start-Process -FilePath (Join-Path $MySqlRoot 'mysql\bin\mysqld.exe') `
        -ArgumentList "--defaults-file=$DefaultsFile", '--standalone' `
        -WorkingDirectory $MySqlRoot `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'mysql.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'mysql.err.log') | Out-Null
}

# OrangeHRM depends on MariaDB, not only Apache.  Do not announce the
# application as started until the database listener is accepting connections;
# otherwise the browser can receive a PHP PDO "connection refused" page.
if ($SelectedApplications -contains 'ORANGE_HRM') {
    Wait-ResearchPort 3306
    Wait-ResearchDatabase (Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe')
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
    # Rebuild the tracked TypeScript server so a controlled source variant is what
    # the launched Node process actually executes; baseline starts rebuild too.
    $Npm = Join-Path $ResearchRoot 'runtime\node-v26.8.1\npm.cmd'
    if (Test-Path -LiteralPath $Npm) {
        & $Npm run build:server --silent --prefix (Join-Path $ResearchRoot 'applications\juice-shop-20.3.0')
        if ($LASTEXITCODE -ne 0) { throw 'Juice Shop server build failed.' }
    }
    Start-Process -FilePath (Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe') `
        -ArgumentList 'build\app.js' `
        -WorkingDirectory (Join-Path $ResearchRoot 'applications\juice-shop-20.3.0') `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'juice-shop.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'juice-shop.err.log') | Out-Null
}

if ($SelectedApplications -contains 'ORANGE_HRM') { Wait-ResearchPort 8080 }
if ($SelectedApplications -contains 'JUICE_SHOP') { Wait-ResearchPort 3000 }

Write-Host "Selected research applications: $($SelectedApplications -join ', ')"
if ($SelectedApplications -contains 'ORANGE_HRM') { Write-Host '  OrangeHRM: http://localhost:8080/orangehrm/' }
if ($SelectedApplications -contains 'JUICE_SHOP') { Write-Host '  Juice Shop: http://localhost:3000/' }
