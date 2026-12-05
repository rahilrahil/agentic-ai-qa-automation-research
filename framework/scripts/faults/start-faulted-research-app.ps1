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
        'JUICE-REGRESSION-SEARCH-BANANA-001')]
    [string]$FaultId,
    [int]$TimingDelayMs = 5000
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$orangeFaults = @('ORANGE-LOCATOR-EMPLOYEE-LIST-001', 'ORANGE-TIMING-LOGIN-001', 'ORANGE-REGRESSION-EMPLOYEE-LIST-001', 'ORANGE-REGRESSION-DASHBOARD-001')
$isOrange = $orangeFaults -contains $FaultId

if ($TimingDelayMs -lt 1 -or $TimingDelayMs -gt 10000) {
    throw 'Timing delay must be between 1 and 10000 milliseconds.'
}

# The fault ID and delay are process-local controls. They never enter agent evidence.
$env:AGENTIC_QA_FAULT_ID = $FaultId
$env:AGENTIC_QA_TIMING_DELAY_MS = [string]$TimingDelayMs

function Wait-ResearchPort {
    param([int]$Port)
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) { return }
        Start-Sleep -Seconds 1
    }
    throw "Fault service did not become ready on port $Port."
}

function Test-ResearchDatabase {
    $MysqlAdmin = Join-Path $ResearchRoot 'runtime\xampp\mysql\bin\mysqladmin.exe'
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
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if (Test-ResearchDatabase) { return }
        Start-Sleep -Seconds 1
    }
    throw 'MariaDB did not pass mysqladmin ping after fault activation.'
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
        $defaultsFile = if ($dataDirectory -eq $recoveryDataDirectory) {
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
        Start-Process (Join-Path $xampp 'apache\bin\httpd.exe') -WorkingDirectory (Join-Path $xampp 'apache\bin') -WindowStyle Hidden | Out-Null
    }
    Wait-ResearchPort 8080
    Write-Output "OrangeHRM fault service started: $FaultId (delay ${TimingDelayMs}ms where applicable)."
} else {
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
        if ($requiresFrontendRestart) {
            & $Npm run build:frontend --silent --prefix $JuiceRoot
            if ($LASTEXITCODE -ne 0) { throw 'Juice Shop frontend fault build failed.' }
        }
        & $Npm run build:server --silent --prefix $JuiceRoot
        if ($LASTEXITCODE -ne 0) { throw 'Juice Shop fault build failed.' }
    }
    if (-not (Get-NetTCPConnection -LocalPort 3000 -State Listen -ErrorAction SilentlyContinue)) {
        Start-Process (Join-Path $ResearchRoot 'runtime\node-v26.8.1\node.exe') -ArgumentList 'build\app.js' -WorkingDirectory $JuiceRoot -WindowStyle Hidden | Out-Null
    }
    Wait-ResearchPort 3000
    Write-Output "Juice Shop fault service started: $FaultId (delay ${TimingDelayMs}ms where applicable)."
}
