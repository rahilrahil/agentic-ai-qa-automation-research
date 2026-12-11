param(
    [Parameter(Mandatory)]
    [ValidateSet(
        'ORANGE-LOCATOR-EMPLOYEE-LIST-001',
        'ORANGE-TIMING-LOGIN-001',
        'ORANGE-REGRESSION-EMPLOYEE-LIST-001',
        'ORANGE-REGRESSION-DASHBOARD-001',
        'JUICE-LOCATOR-SEARCH-APPLE-001',
        'JUICE-TIMING-SEARCH-APPLE-001',
        'JUICE-REGRESSION-SEARCH-APPLE-001',
        'JUICE-REGRESSION-SEARCH-BANANA-001',
        'PETCLINIC-LOCATOR-OWNER-SEARCH-001',
        'PETCLINIC-TIMING-OWNER-SEARCH-001',
        'PETCLINIC-REGRESSION-OWNER-SEARCH-001',
        'PETCLINIC-REGRESSION-OWNER-SEARCH-002')]
    [string]$FaultId,
    [int]$TimingDelayMs = 5000
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$LogDirectory = Join-Path $ResearchRoot 'logs'
New-Item -ItemType Directory -Path $LogDirectory -Force | Out-Null
$FileSha256 = {
    param([string]$Path)
    $sha = [Security.Cryptography.SHA256]::Create()
    $stream = [IO.File]::OpenRead($Path)
    try {
        ([BitConverter]::ToString($sha.ComputeHash($stream))).Replace('-', '').ToLowerInvariant()
    } finally {
        $stream.Dispose()
        $sha.Dispose()
    }
}
$orangeFaults    = @('ORANGE-LOCATOR-EMPLOYEE-LIST-001', 'ORANGE-TIMING-LOGIN-001', 'ORANGE-REGRESSION-EMPLOYEE-LIST-001', 'ORANGE-REGRESSION-DASHBOARD-001')
$petclinicFaults = @('PETCLINIC-LOCATOR-OWNER-SEARCH-001', 'PETCLINIC-TIMING-OWNER-SEARCH-001', 'PETCLINIC-REGRESSION-OWNER-SEARCH-001', 'PETCLINIC-REGRESSION-OWNER-SEARCH-002')
$isOrange     = $orangeFaults    -contains $FaultId
$isPetClinic  = $petclinicFaults -contains $FaultId

if ($TimingDelayMs -lt 1 -or $TimingDelayMs -gt 10000) {
    throw 'Timing delay must be between 1 and 10000 milliseconds.'
}

# The fault ID and delay are process-local controls. They never enter agent evidence.
$env:AGENTIC_QA_FAULT_ID = $FaultId
$env:AGENTIC_QA_TIMING_DELAY_MS = [string]$TimingDelayMs

function Wait-ResearchPort {
    param([int]$Port, [int]$MaxAttempts = 30)
    for ($attempt = 0; $attempt -lt $MaxAttempts; $attempt++) {
        if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) { return }
        Start-Sleep -Seconds 1
    }
    throw "Fault service did not become ready on port $Port."
}

function Test-ResearchDatabase {
    $MysqlAdmin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe'
    if (-not (Test-Path -LiteralPath $MysqlAdmin)) { return $false }
    $Password = if ($env:ORANGEHRM_DB_ROOT_PASSWORD) { $env:ORANGEHRM_DB_ROOT_PASSWORD } else { '' }
    # --connect-timeout caps each call so a half-initialised mysqld (port open,
    # accept-queue not yet serving) cannot block the fault lifecycle indefinitely.
    & $MysqlAdmin --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" --connect-timeout=5 ping --silent *> $null
    if ($LASTEXITCODE -ne 0) { return $false }
    $MysqlClient = Join-Path (Split-Path -Parent $MysqlAdmin) 'mysql.exe'
    & $MysqlClient --protocol=tcp --host=127.0.0.1 --port=3306 --user=root "--password=$Password" `
        --connect-timeout=5 --batch --skip-column-names --execute 'SELECT COUNT(*) FROM orangehrm_research.hs_hr_employee' *> $null
    return ($LASTEXITCODE -eq 0)
}

function Wait-ResearchDatabase {
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if (Test-ResearchDatabase) { return }
        Start-Sleep -Seconds 1
    }
    throw 'MariaDB did not pass mysqladmin ping after fault activation.'
}

function Wait-ResearchHttpEndpoint {
    # Polls the given URL until it returns a non-5xx HTTP status (or a network
    # connection is accepted), so that fault lifecycle scripts only return once
    # the application is actually serving content — not just when the TCP port
    # is bound. This mirrors what Wait-ResearchDatabase does for MySQL: binding
    # the listen socket and being ready to serve are two distinct events.
    # TimeoutSec must be set above the fault's artificial delay when the fault
    # targets the application entry point (e.g. ORANGE-TIMING-LOGIN-001 patches
    # web/index.php, so every request is delayed by TimingDelayMs).
    param([string]$Url, [int]$MaxAttempts = 60, [int]$TimeoutSec = 5)
    for ($attempt = 0; $attempt -lt $MaxAttempts; $attempt++) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSec -ErrorAction Stop
            if ($response.StatusCode -lt 500) { return }
        } catch [System.Net.WebException] {
            # A WebException with a response (e.g. 4xx) still means the app is up.
            if ($_.Exception.Response -ne $null) { return }
        } catch {}
        Start-Sleep -Seconds 1
    }
    throw "Research application HTTP endpoint did not become ready within ${MaxAttempts}s: $Url"
}

function Invoke-BoundedBuild {
    param(
        [string]$FilePath,
        [string[]]$Arguments,
        [string]$WorkingDirectory,
        [string]$LogPrefix,
        [int]$TimeoutSeconds = 180
    )
    $stdout = Join-Path (Join-Path $ResearchRoot 'logs') "$LogPrefix.out.log"
    $stderr = Join-Path (Join-Path $ResearchRoot 'logs') "$LogPrefix.err.log"
    $process = Start-Process -FilePath $FilePath -ArgumentList $Arguments -WorkingDirectory $WorkingDirectory `
        -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    if (-not $process.WaitForExit($TimeoutSeconds * 1000)) {
        Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
        throw "Fault build timed out after ${TimeoutSeconds}s. See $stdout and $stderr."
    }
    # npm.cmd may return a process object whose ExitCode is not populated even
    # after its child node process completed successfully. Treat a populated
    # non-zero code as failure; the build logs remain the evidence for review.
    if ($null -ne $process.ExitCode -and $process.ExitCode -ne 0) {
        throw "Fault build failed with exit code $($process.ExitCode). See $stdout and $stderr."
    }
}

if ($isOrange) {
    # OrangeHRM serves the Vue bundle from web/dist. Rebuild it after a source
    # fault patch so the browser executes the controlled variant that was
    # activated, rather than a stale compiled bundle.
    $Npm = Join-Path $ResearchRoot 'runtime\node-v26.8.1\npm.cmd'
    $OrangeClient = Join-Path $ResearchRoot 'applications\orangehrm-5.9\src\client'
    if (-not (Test-Path -LiteralPath $Npm)) {
        throw "Pinned Node/npm runtime not found: $Npm"
    }
    if (-not (Test-Path -LiteralPath (Join-Path $OrangeClient 'package.json'))) {
        throw "OrangeHRM client package manifest not found: $OrangeClient"
    }
    # Only the locator variant changes the Vue client. Timing and regression
    # variants patch PHP/API files and must not block on an unrelated client build.
    if ($FaultId -eq 'ORANGE-LOCATOR-EMPLOYEE-LIST-001') {
        Invoke-BoundedBuild -FilePath $Npm -Arguments @('run', 'build', '--prefix', $OrangeClient) `
            -WorkingDirectory $ResearchRoot -LogPrefix 'orangehrm-fault-client-build'
    }

    $xampp = Join-Path $ResearchRoot 'runtime\xampp'
    if (-not (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue)) {
        $recoveryDataDirectory = Join-Path $xampp 'mysql\data-recovery-20261204'
        $dataDirectory = if ($env:ORANGEHRM_MYSQL_DATA_DIRECTORY) {
            $env:ORANGEHRM_MYSQL_DATA_DIRECTORY
        } elseif (Test-Path -LiteralPath $recoveryDataDirectory -PathType Container) {
            $recoveryDataDirectory
        } else {
            Join-Path $xampp 'mysql\data'
        }
        # ORANGEHRM_MYSQL_INI_FILE overrides the defaults-file so a controlled data
        # directory (e.g. data-fresh-20261208) can be paired with its own ini rather
        # than falling back to the original my.ini or the missing my-research-recovery.ini.
        $defaultsFile = if ($env:ORANGEHRM_MYSQL_INI_FILE) {
            $env:ORANGEHRM_MYSQL_INI_FILE
        } elseif ($dataDirectory -eq $recoveryDataDirectory) {
            'mysql\bin\my-research-recovery.ini'
        } else {
            'mysql\bin\my.ini'
        }
        Start-Process (Join-Path $xampp 'mysql\bin\mysqld.exe') `
            -ArgumentList "--defaults-file=$defaultsFile",'--standalone' `
            -WorkingDirectory $xampp -WindowStyle Hidden | Out-Null
    }
    Wait-ResearchPort 3306
    Wait-ResearchDatabase
    if (-not (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue)) {
        # Pass the explicit config file so Apache uses the research vhost configuration
        # rather than its compiled-in ServerRoot default, which may differ on this machine.
        $httpdConf = if ($env:ORANGEHRM_HTTPD_CONF) {
            $env:ORANGEHRM_HTTPD_CONF
        } else {
            Join-Path $xampp 'apache\conf\httpd.conf'
        }
        Start-Process (Join-Path $xampp 'apache\bin\httpd.exe') `
            -ArgumentList @('-f', $httpdConf) `
            -WorkingDirectory (Join-Path $xampp 'apache\bin') -WindowStyle Hidden | Out-Null
    }
    Wait-ResearchPort 8080
    # Timing faults patch web/index.php so every request is delayed by TimingDelayMs.
    # The HTTP timeout must exceed that delay or Invoke-WebRequest times out every
    # attempt and the health check loops for 60+ attempts (observed: >360s hang).
    $httpTimeoutSec = [Math]::Max(10, [int][Math]::Ceiling($TimingDelayMs / 1000.0) + 5)
    Wait-ResearchHttpEndpoint -Url 'http://localhost:8080/orangehrm/web/index.php/auth/login' -TimeoutSec $httpTimeoutSec
    Write-Output "OrangeHRM fault service started: $FaultId (delay ${TimingDelayMs}ms where applicable)."
} elseif (-not $isPetClinic) {
    $Npm = Join-Path $ResearchRoot 'runtime\node-v26.8.1\npm.cmd'
    $JuiceRoot = Join-Path $ResearchRoot 'applications\juice-shop-20.3.0'
    $requiresFrontendRestart = $FaultId -in @('JUICE-LOCATOR-SEARCH-APPLE-001', 'JUICE-REGRESSION-SEARCH-APPLE-001', 'JUICE-REGRESSION-SEARCH-BANANA-001')
    if ($requiresFrontendRestart) {
        # A locator fault changes the compiled frontend artifact. A listener
        # that predates the rebuild would continue serving the clean bundle,
        # so stop only the process currently owning the controlled Juice Shop
        # port before starting the rebuilt artifact below.
        $listener = Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue
        if ($listener) {
            $owner = Get-Process -Id $listener.OwningProcess -ErrorAction SilentlyContinue
            if ($owner -and $owner.ProcessName -in @('node', 'nodejs')) {
                Stop-Process -Id $owner.Id -Force -ErrorAction Stop
                Start-Sleep -Milliseconds 500
            } else {
                throw "Port 3000 is occupied by a non-Node process; refusing to replace it for fault activation."
            }
        }
    }
    if (Test-Path -LiteralPath $Npm) {
        # Only the locator variant changes a frontend template. Timing and
        # server-side variants must not pay for (or alter) an unrelated bundle.
        # For locator drift, rebuild before the server so the browser receives
        # the activated source artifact rather than a stale dist bundle.
        # Invoke-BoundedBuild caps each npm run at 180s so a hung node process
        # cannot block the fault lifecycle and therefore the matrix indefinitely.
        if ($requiresFrontendRestart) {
            Invoke-BoundedBuild -FilePath $Npm -Arguments @('run', 'build:frontend', '--silent', '--prefix', $JuiceRoot) `
                -WorkingDirectory $ResearchRoot -LogPrefix 'juice-shop-fault-frontend-build'
        }
        Invoke-BoundedBuild -FilePath $Npm -Arguments @('run', 'build:server', '--silent', '--prefix', $JuiceRoot) `
            -WorkingDirectory $ResearchRoot -LogPrefix 'juice-shop-fault-server-build'
    }
    if (-not (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue)) {
        # Detach the faulted Node service from the launching PowerShell console.
        # Without redirection, closing the launcher can terminate the service and
        # turn the next matrix entry into an avoidable connection-refused failure.
        $juiceFaultStdout = Join-Path $LogDirectory 'juice-shop-fault.out.log'
        $juiceFaultStderr = Join-Path $LogDirectory 'juice-shop-fault.err.log'
        Start-Process -FilePath (Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe') `
            -ArgumentList 'build\app.js' `
            -WorkingDirectory $JuiceRoot `
            -WindowStyle Hidden `
            -RedirectStandardOutput $juiceFaultStdout `
            -RedirectStandardError $juiceFaultStderr | Out-Null
    }
    Wait-ResearchPort 3000
    Wait-ResearchHttpEndpoint -Url 'http://localhost:3000/'
    Write-Output "Juice Shop fault service started: $FaultId (delay ${TimingDelayMs}ms where applicable)."
}

if ($isPetClinic) {
    $Java = Join-Path $ResearchRoot 'runtime\jdk-21\bin\java.exe'
    if (-not (Test-Path -LiteralPath $Java)) {
        # Fall back to PATH java if the pinned runtime is absent.
        $Java = 'java'
    }
    $PetClinicJarDir = Join-Path $ResearchRoot 'applications\spring-petclinic'
    $PetClinicBaselineJar = Join-Path $PetClinicJarDir 'spring-petclinic.jar'
    if (-not (Test-Path -LiteralPath $PetClinicBaselineJar)) {
        throw "PetClinic baseline JAR not found: $PetClinicBaselineJar"
    }
    $baselineHash = & $FileSha256 $PetClinicBaselineJar
    $variantRoot = Join-Path $PetClinicJarDir 'fault-variants'
    $baselineHashFile = Join-Path $variantRoot 'baseline.sha256'
    if (-not (Test-Path -LiteralPath $baselineHashFile) -or
        (Get-Content -LiteralPath $baselineHashFile -Raw).Trim().ToLowerInvariant() -ne $baselineHash) {
        throw 'PetClinic baseline hash does not match the prepared fault-variant set.'
    }
    $PetClinicJar = Join-Path (Join-Path $variantRoot $baselineHash) "$FaultId.jar"
    $variantManifestPath = "$PetClinicJar.manifest"
    if (-not (Test-Path -LiteralPath $PetClinicJar) -or -not (Test-Path -LiteralPath $variantManifestPath)) {
        throw "Verified PetClinic fault variant is missing: $PetClinicJar"
    }
    $variantManifest = @{}
    foreach ($line in Get-Content -LiteralPath $variantManifestPath) {
        $parts = $line -split '=', 2
        if ($parts.Count -eq 2) { $variantManifest[$parts[0]] = $parts[1] }
    }
    $actualVariantHash = & $FileSha256 $PetClinicJar
    if ($variantManifest['baselineSha256'] -ne $baselineHash -or $variantManifest['variantSha256'] -ne $actualVariantHash) {
        throw "PetClinic fault variant failed its baseline/hash manifest check: $PetClinicJar"
    }
    if (-not (Get-NetTCPConnection -LocalPort 8090 -State Listen -ErrorAction SilentlyContinue)) {
        Start-Process $Java -ArgumentList @('-jar', $PetClinicJar, '--server.port=8090') `
            -WorkingDirectory (Split-Path -Parent $PetClinicJar) `
            -WindowStyle Hidden `
            -RedirectStandardOutput (Join-Path $LogDirectory 'petclinic-fault.out.log') `
            -RedirectStandardError  (Join-Path $LogDirectory 'petclinic-fault.err.log') | Out-Null
    }
    # Spring Boot binds the listen socket late in its startup sequence.
    # 180 attempts (3 minutes) is needed for PetClinic on this machine.
    Wait-ResearchPort 8090 -MaxAttempts 180
    # PetClinic template faults (TIMING) add a client-side 8-second delay; the
    # HTTP readiness check targets the home page, which is unaffected by the
    # ownersList template, so a standard 5-second timeout is safe here.
    Wait-ResearchHttpEndpoint -Url 'http://localhost:8090/' -MaxAttempts 120
    Write-Output "PetClinic fault service started: $FaultId."
}
