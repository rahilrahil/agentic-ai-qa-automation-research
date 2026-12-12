param(
    # Recompile generated SPA assets only after resetting a frontend locator fault.
    [switch]$RebuildJuiceShopFrontend
)

$ErrorActionPreference = 'Stop'

$ResearchRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$DefaultConfigPath = Join-Path $ResearchRoot 'framework\src\main\resources\framework.properties'
. (Join-Path $ResearchRoot 'execution-configuration.ps1')
$SelectedApplications = Get-SelectedResearchApplications -MasterConfigPath $DefaultConfigPath
$LogDirectory = Join-Path $ResearchRoot 'logs'
New-Item -ItemType Directory -Path $LogDirectory -Force | Out-Null

if ($RebuildJuiceShopFrontend -and $SelectedApplications -notcontains 'JUICE_SHOP') {
    throw 'Juice Shop frontend rebuild requested, but JUICE_SHOP is not selected.'
}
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

if ($RebuildJuiceShopFrontend -and (Test-ResearchPort -Port 3000)) {
    throw 'Juice Shop must be stopped before rebuilding its baseline frontend bundle.'
}

function Wait-ResearchPort {
    param([int]$Port, [int]$MaxAttempts = 30)
    for ($attempt = 0; $attempt -lt $MaxAttempts; $attempt++) {
        if (Test-ResearchPort $Port) { return }
        Start-Sleep -Seconds 1
    }
    throw "Research application did not become ready on port $Port."
}

function Test-ResearchDatabase {
    param([string]$MysqlAdmin)

    if (-not (Test-Path -LiteralPath $MysqlAdmin)) { return $false }
    $Password = if ($env:ORANGEHRM_DB_ROOT_PASSWORD) { $env:ORANGEHRM_DB_ROOT_PASSWORD } else { '' }
    # --connect-timeout caps each call so a half-initialised mysqld (port open,
    # accept-queue not yet serving) cannot block the warm-up indefinitely.
    & $MysqlAdmin --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" --connect-timeout=5 ping --silent *> $null
    if ($LASTEXITCODE -ne 0) { return $false }
    $MysqlClient = Join-Path (Split-Path -Parent $MysqlAdmin) 'mysql.exe'
    & $MysqlClient --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" `
        --connect-timeout=5 --batch --skip-column-names --execute 'SELECT COUNT(*) FROM orangehrm_research.hs_hr_employee' *> $null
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
    # ORANGEHRM_MYSQL_INI_FILE lets a controlled data directory (e.g. data-fresh-20261208)
    # be paired with its own ini rather than falling back to my.ini or my-research-recovery.ini.
    $DefaultsFile = if ($env:ORANGEHRM_MYSQL_INI_FILE) {
        $env:ORANGEHRM_MYSQL_INI_FILE
    } elseif ($DataDirectory -eq $RecoveryDataDirectory) {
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
    # Pass the explicit config file so Apache uses the research vhost configuration
    # rather than its compiled-in ServerRoot default, which may differ on this machine.
    $HttpdConf = if ($env:ORANGEHRM_HTTPD_CONF) {
        $env:ORANGEHRM_HTTPD_CONF
    } else {
        Join-Path $ResearchRoot 'runtime\xampp\apache\conf\httpd.conf'
    }
    Start-Process -FilePath (Join-Path $ApacheBin 'httpd.exe') `
        -ArgumentList @('-f', $HttpdConf) `
        -WorkingDirectory $ApacheBin `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'apache.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'apache.err.log') | Out-Null
}

if ($SelectedApplications -contains 'SPRING_PET_CLINIC' -and -not (Test-ResearchPort 8090)) {
    $PetClinicJar = Join-Path $ResearchRoot 'applications\spring-petclinic\spring-petclinic.jar'
    if (-not (Test-Path -LiteralPath $PetClinicJar -PathType Leaf)) {
        throw "Spring PetClinic JAR not found: $PetClinicJar. Download it from https://github.com/spring-projects/spring-petclinic and place it at that path."
    }
    Start-Process -FilePath 'java' `
        -ArgumentList @('-jar', $PetClinicJar, '--server.port=8090') `
        -WorkingDirectory (Split-Path -Parent $PetClinicJar) `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'petclinic.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'petclinic.err.log') | Out-Null
}

if ($SelectedApplications -contains 'JUICE_SHOP' -and -not (Test-ResearchPort 3000)) {
    # Rebuild generated frontend assets only after a locator fault has been
    # reset; an ordinary server restart does not need a costly SPA compilation.
    $Npm = Join-Path $ResearchRoot 'runtime\node-v26.8.1\npm.cmd'
    $JuiceRoot = Join-Path $ResearchRoot 'applications\juice-shop-20.3.0'
    if (Test-Path -LiteralPath $Npm) {
        if ($RebuildJuiceShopFrontend) {
            $frontendStdout = Join-Path $LogDirectory 'juice-shop-baseline-frontend-build.out.log'
            $frontendStderr = Join-Path $LogDirectory 'juice-shop-baseline-frontend-build.err.log'
            $frontendBuild = Start-Process -FilePath $Npm `
                -ArgumentList @('run', 'build:frontend', '--silent', '--prefix', $JuiceRoot) `
                -WorkingDirectory $ResearchRoot `
                -WindowStyle Hidden `
                -RedirectStandardOutput $frontendStdout `
                -RedirectStandardError $frontendStderr `
                -PassThru
            if (-not $frontendBuild.WaitForExit(600 * 1000)) {
                Stop-Process -Id $frontendBuild.Id -Force -ErrorAction SilentlyContinue
                throw "Juice Shop baseline frontend build timed out (600s). Build logs: $frontendStdout / $frontendStderr"
            }
            if ($null -ne $frontendBuild.ExitCode -and $frontendBuild.ExitCode -ne 0) {
                throw "Juice Shop baseline frontend build failed (exit $($frontendBuild.ExitCode)). Build logs: $frontendStdout / $frontendStderr"
            }
        }

        # Redirect build stdout/stderr to log files so the npm process never blocks
        # on a full pipe buffer when this script is called from a Java ProcessBuilder
        # with inheritIO(). An unredirected synchronous build can deadlock: TypeScript
        # fills the inherited pipe, the background-job reader only drains every 5s,
        # and the build hangs indefinitely (observed: >300s timeout in fault reset).
        $buildStdout = Join-Path $LogDirectory 'juice-shop-baseline-build.out.log'
        $buildStderr = Join-Path $LogDirectory 'juice-shop-baseline-build.err.log'
        $buildProcess = Start-Process -FilePath $Npm `
            -ArgumentList @('run', 'build:server', '--silent', '--prefix', $JuiceRoot) `
            -WorkingDirectory $ResearchRoot `
            -WindowStyle Hidden `
            -RedirectStandardOutput $buildStdout `
            -RedirectStandardError $buildStderr `
            -PassThru
        # 10 minutes is generous; a full TypeScript build from scratch took ~7 min
        # on this machine. Incremental rebuilds after a single-file fault reset are
        # much faster (~1–2 min), so this cap only fires on a genuine build failure.
        if (-not $buildProcess.WaitForExit(600 * 1000)) {
            Stop-Process -Id $buildProcess.Id -Force -ErrorAction SilentlyContinue
            throw "Juice Shop server build timed out (600s). Build logs: $buildStdout / $buildStderr"
        }
        if ($null -ne $buildProcess.ExitCode -and $buildProcess.ExitCode -ne 0) {
            throw "Juice Shop server build failed (exit $($buildProcess.ExitCode)). Build logs: $buildStdout / $buildStderr"
        }
    } elseif ($RebuildJuiceShopFrontend) {
        throw "Pinned Node/npm runtime not found: $Npm"
    }
    Start-Process -FilePath (Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe') `
        -ArgumentList 'build\app.js' `
        -WorkingDirectory (Join-Path $ResearchRoot 'applications\juice-shop-20.3.0') `
        -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $LogDirectory 'juice-shop.out.log') `
        -RedirectStandardError (Join-Path $LogDirectory 'juice-shop.err.log') | Out-Null
}

function Wait-ResearchHttpEndpoint {
    # Polls the given URL until it returns a non-5xx HTTP status (or a network
    # connection is accepted). Binding the TCP port and being ready to serve HTTP
    # content are two distinct events; this function closes that gap so callers
    # only return once the application is genuinely reachable.
    param([string]$Url, [int]$MaxAttempts = 60)
    for ($attempt = 0; $attempt -lt $MaxAttempts; $attempt++) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 5 -ErrorAction Stop
            if ($response.StatusCode -lt 500) { return }
        } catch [System.Net.WebException] {
            if ($_.Exception.Response -ne $null) { return }
        } catch {}
        Start-Sleep -Seconds 1
    }
    throw "Research application HTTP endpoint did not become ready within ${MaxAttempts}s: $Url"
}

if ($SelectedApplications -contains 'ORANGE_HRM') {
    Wait-ResearchPort 8080
    Wait-ResearchHttpEndpoint -Url 'http://localhost:8080/orangehrm/web/index.php/auth/login'
}
if ($SelectedApplications -contains 'JUICE_SHOP') {
    Wait-ResearchPort 3000
    Wait-ResearchHttpEndpoint -Url 'http://localhost:3000/'
}
if ($SelectedApplications -contains 'SPRING_PET_CLINIC') {
    # Spring Boot binds the listen socket late in its startup sequence.
    # 180 attempts (3 minutes) is needed for PetClinic on this machine.
    Wait-ResearchPort 8090 -MaxAttempts 180
    Wait-ResearchHttpEndpoint -Url 'http://localhost:8090/' -MaxAttempts 120
}

Write-Host "Selected research applications: $($SelectedApplications -join ', ')"
if ($SelectedApplications -contains 'ORANGE_HRM') { Write-Host '  OrangeHRM: http://localhost:8080/orangehrm/' }
if ($SelectedApplications -contains 'JUICE_SHOP') { Write-Host '  Juice Shop: http://localhost:3000/' }
if ($SelectedApplications -contains 'SPRING_PET_CLINIC') { Write-Host '  Spring PetClinic: http://localhost:8090/' }
