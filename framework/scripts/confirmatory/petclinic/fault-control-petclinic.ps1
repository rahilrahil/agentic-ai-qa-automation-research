<#
.SYNOPSIS
  Spring PetClinic implementation of the confirmatory fault-control contract (see ..\fault-control.ps1).
.DESCRIPTION
  -Command Activate   -FaultId <id>  make the fault active and the seeded data clean (idempotent)
  -Command ResetState -FaultId <id>  same fault, seeded data restored, proxy state re-armed
  -Command Baseline                  remove every fault and verify the clean, hash-pinned jar
  -Command RestartApp -FaultId <id>  unconditional application restart with the fault left in place
                                     (the effect of a restart action; not part of the shared contract)
  -Command Stop                      stop every process this script started (not part of the contract)

  Two fault kinds exist, selected by the files under faults\confirmatory\petclinic:
    <id>.html + <id>.manifest   source fault: a Thymeleaf template replaced inside a hash-pinned copy of
                                the jar. The clean jar is never modified.
    <id>.proxy.properties       network-path fault: tools\FaultProxy.java between browser and application
                                (browserBaseUrl = proxy, directBaseUrl = the application itself).

  The last stdout line of Activate, ResetState, Baseline and RestartApp is one JSON object
  {"browserBaseUrl":"...","directBaseUrl":"..."}. The fault id is a process-local control and is never
  served to the browser.

  Ownership rule: only processes recorded in the state file, or a PetClinic jar of this research
  workspace found on the application port, are ever stopped. Any other listener on 8090 or 8190 aborts the
  command instead of being killed.
#>
param(
    [Parameter(Mandatory)][ValidateSet('Activate', 'ResetState', 'Baseline', 'RestartApp', 'Stop')][string]$Command,
    [string]$FaultId = ''
)
$ErrorActionPreference = 'Stop'

$FrameworkRoot = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$JarDirectory = Join-Path $ResearchRoot 'applications\spring-petclinic'
$BaselineJar = Join-Path $JarDirectory 'spring-petclinic.jar'
$VariantRoot = Join-Path $JarDirectory 'fault-variants'
$BaselineHashFile = Join-Path $VariantRoot 'baseline.sha256'
$FaultDirectory = Join-Path $FrameworkRoot 'faults\confirmatory\petclinic'
$ProxySource = Join-Path $FrameworkRoot 'tools\FaultProxy.java'
$JavaExe = Join-Path $ResearchRoot 'runtime\jdk-21\bin\java.exe'
$JarTool = Join-Path $ResearchRoot 'runtime\jdk-21\bin\jar.exe'
$LogDirectory = Join-Path $ResearchRoot 'logs'
$StateFile = Join-Path $LogDirectory 'petclinic-confirmatory.state.json'
$AppPort = 8090
$ProxyPort = 8190
$DirectBaseUrl = "http://localhost:$AppPort"
$ProxyBaseUrl = "http://127.0.0.1:$ProxyPort"
# A baseline-only marker of the find-owners page; the baseline check refuses a jar that lacks it.
$BaselineFindMarker = '<button type="submit" class="btn btn-primary"'

New-Item -ItemType Directory -Path $LogDirectory -Force | Out-Null

function Write-Log([string]$Message) { Write-Host "[petclinic-fault-control] $Message" }

function Get-FileSha256([string]$Path) {
    $sha = [Security.Cryptography.SHA256]::Create()
    $stream = [IO.File]::OpenRead($Path)
    try { return ([BitConverter]::ToString($sha.ComputeHash($stream))).Replace('-', '').ToLowerInvariant() }
    finally { $stream.Dispose(); $sha.Dispose() }
}

function Read-KeyValueFile([string]$Path) {
    $values = @{}
    foreach ($line in Get-Content -LiteralPath $Path) {
        $parts = $line -split '=', 2
        if ($parts.Count -eq 2) { $values[$parts[0].Trim()] = $parts[1].Trim() }
    }
    return $values
}

function Get-HttpResult([string]$Url, [int]$TimeoutSec = 10) {
    try {
        $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSec -MaximumRedirection 0 -ErrorAction Stop
        return @{ Status = [int]$response.StatusCode; Body = [string]$response.Content }
    } catch {
        $failed = $_.Exception.Response
        if ($null -ne $failed) { return @{ Status = [int]$failed.StatusCode; Body = '' } }
        return @{ Status = -1; Body = '' }
    }
}

# ---- state ---------------------------------------------------------------------------------------

function Read-State {
    if (Test-Path -LiteralPath $StateFile) { return Get-Content -LiteralPath $StateFile -Raw | ConvertFrom-Json }
    return [pscustomobject]@{ appPid = 0; appJar = ''; seedFingerprint = ''; proxyPid = 0; proxyRules = '' }
}

function Save-State($State) {
    $State | ConvertTo-Json | Set-Content -LiteralPath $StateFile -Encoding ascii
}

# ---- processes -----------------------------------------------------------------------------------

function Get-CommandLine([int]$ProcessId) {
    $process = Get-CimInstance Win32_Process -Filter "ProcessId=$ProcessId" -ErrorAction SilentlyContinue
    if ($null -eq $process) { return '' }
    return [string]$process.CommandLine
}

function Get-PortOwner([int]$Port) {
    $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($null -eq $listener) { return 0 }
    return [int]$listener.OwningProcess
}

function Wait-PortFree([int]$Port) {
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        if ((Get-PortOwner $Port) -eq 0) { return }
        Start-Sleep -Milliseconds 500
    }
    throw "Port $Port did not become free after the owning process was stopped."
}

function Stop-OwnedProcess([int]$ProcessId) {
    Stop-Process -Id $ProcessId -Force -ErrorAction SilentlyContinue
}

function Stop-App {
    $owner = Get-PortOwner $AppPort
    if ($owner -eq 0) { return }
    $commandLine = Get-CommandLine $owner
    if ($commandLine -notlike "*$JarDirectory*") {
        throw "Port $AppPort is held by a process that is not a PetClinic jar of this workspace (pid $owner); refusing to stop it."
    }
    Stop-OwnedProcess $owner
    Wait-PortFree $AppPort
}

function Stop-Proxy {
    $owner = Get-PortOwner $ProxyPort
    if ($owner -eq 0) { return }
    if ((Get-CommandLine $owner) -notlike '*FaultProxy.java*') {
        throw "Port $ProxyPort is held by a process that is not the fault proxy (pid $owner); refusing to stop it."
    }
    Stop-OwnedProcess $owner
    Wait-PortFree $ProxyPort
}

function Start-Detached([string]$Executable, [string[]]$Arguments, [string]$WorkingDirectory, [string]$OutputLog, [string]$ErrorLog) {
    # Invariant: the server must not inherit this script's stdout pipe. The study runs this script with its
    # output captured; a server that holds the pipe open keeps the caller waiting for end-of-stream until the
    # server exits. Creating it through WMI (not as a child of this process) leaves it with only its log files.
    $quoted = (@($Executable) + $Arguments | ForEach-Object { '"' + $_ + '"' }) -join ' '
    $commandLine = 'cmd.exe /c "' + $quoted + ' > "' + $OutputLog + '" 2> "' + $ErrorLog + '""'
    $created = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{ CommandLine = $commandLine; CurrentDirectory = $WorkingDirectory }
    if ($created.ReturnValue -ne 0) { throw "Could not start $Executable (WMI return value $($created.ReturnValue))." }
    return [int]$created.ProcessId
}

function Wait-ServerReady([int]$LauncherPid, [int]$Port, [scriptblock]$IsReady, [int]$Attempts, [int]$PauseMilliseconds, [string]$Name) {
    for ($attempt = 0; $attempt -lt $Attempts; $attempt++) {
        if ($null -eq (Get-Process -Id $LauncherPid -ErrorAction SilentlyContinue)) { throw "$Name exited during startup; see the logs under $LogDirectory." }
        if ((& $IsReady) -and (Get-PortOwner $Port) -ne 0) { return [int](Get-PortOwner $Port) }
        Start-Sleep -Milliseconds $PauseMilliseconds
    }
    Stop-OwnedProcess $LauncherPid
    throw "$Name did not become ready within the startup deadline."
}

function Start-App([string]$JarPath) {
    $arguments = @("-Djdk.net.unixdomain.tmpdir=$LogDirectory", '-jar', $JarPath, "--server.port=$AppPort")
    $launcher = Start-Detached $JavaExe $arguments $JarDirectory (Join-Path $LogDirectory 'petclinic-confirmatory.out.log') (Join-Path $LogDirectory 'petclinic-confirmatory.err.log')
    # Spring Boot binds its listen socket late; the in-memory H2 database is reseeded on every start.
    return Wait-ServerReady $launcher $AppPort { (Get-HttpResult "$DirectBaseUrl/owners/find" 5).Status -eq 200 } 240 750 'PetClinic'
}

function Start-Proxy([string]$RulesPath) {
    $arguments = @("-Djdk.net.unixdomain.tmpdir=$LogDirectory", $ProxySource, "$ProxyPort", $DirectBaseUrl, $RulesPath)
    $launcher = Start-Detached $JavaExe $arguments $FrameworkRoot (Join-Path $LogDirectory 'petclinic-confirmatory.proxy.out.log') (Join-Path $LogDirectory 'petclinic-confirmatory.proxy.err.log')
    # The arm endpoint answers 204 only once the proxy is serving; it also starts the activation clock.
    return Wait-ServerReady $launcher $ProxyPort { (Get-HttpResult "$ProxyBaseUrl/__fault/arm" 3).Status -eq 204 } 120 500 'Fault proxy'
}

# ---- baseline pinning and variant jars (same approach as the pilot's PetClinic fault variants) ------

function Get-PinnedBaselineHash {
    if (-not (Test-Path -LiteralPath $BaselineJar)) { throw "PetClinic baseline jar not found: $BaselineJar" }
    $hash = Get-FileSha256 $BaselineJar
    if (Test-Path -LiteralPath $BaselineHashFile) {
        $recorded = (Get-Content -LiteralPath $BaselineHashFile -Raw).Trim().ToLowerInvariant()
        if ($recorded -ne $hash) {
            throw "PetClinic baseline jar changed after the variant set was prepared. Expected SHA-256 $recorded; found $hash."
        }
    } else {
        New-Item -ItemType Directory -Path $VariantRoot -Force | Out-Null
        Set-Content -LiteralPath $BaselineHashFile -Value $hash -Encoding ascii
    }
    return $hash
}

function Test-VariantArchive([string]$ArchivePath, [string]$Entry, [string]$ExpectedEntryHash) {
    Add-Type -Assembly 'System.IO.Compression.FileSystem'
    $archive = [IO.Compression.ZipFile]::OpenRead($ArchivePath)
    try {
        $names = [Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
        $matches = @()
        foreach ($item in $archive.Entries) {
            if (-not $names.Add($item.FullName)) { throw "Duplicate ZIP entry in variant: $($item.FullName)" }
            if ($item.FullName -eq $Entry) { $matches += $item }
            # Reading every entry to its end surfaces decompression and CRC errors before first use.
            $stream = $item.Open()
            try { $buffer = [byte[]]::new(65536); while ($stream.Read($buffer, 0, $buffer.Length) -gt 0) { } }
            finally { $stream.Dispose() }
        }
        if ($matches.Count -ne 1) { throw "Expected exactly one '$Entry' entry in the variant; found $($matches.Count)." }
        $stream = $matches[0].Open()
        $sha = [Security.Cryptography.SHA256]::Create()
        try { $actual = ([BitConverter]::ToString($sha.ComputeHash($stream))).Replace('-', '').ToLowerInvariant() }
        finally { $stream.Dispose(); $sha.Dispose() }
        if ($actual -ne $ExpectedEntryHash) { throw "Variant template content does not match the approved template for $Entry." }
    } finally { $archive.Dispose() }
}

function Get-VariantJar([string]$Id, [string]$BaselineHash) {
    $template = Join-Path $FaultDirectory "$Id.html"
    $entry = (Read-KeyValueFile (Join-Path $FaultDirectory "$Id.manifest"))['entry']
    if (-not $entry) { throw "Fault manifest for $Id has no entry." }
    $directory = Join-Path $VariantRoot $BaselineHash
    $variant = Join-Path $directory "conf-$Id.jar"
    $variantManifest = "$variant.manifest"
    $templateHash = Get-FileSha256 $template

    $cached = $false
    if ((Test-Path -LiteralPath $variant) -and (Test-Path -LiteralPath $variantManifest)) {
        $recorded = Read-KeyValueFile $variantManifest
        $cached = $recorded['baselineSha256'] -eq $BaselineHash -and $recorded['templateSha256'] -eq $templateHash `
            -and $recorded['entry'] -eq $entry -and $recorded['variantSha256'] -eq (Get-FileSha256 $variant)
    }
    if (-not $cached) {
        New-Item -ItemType Directory -Path $directory -Force | Out-Null
        $token = [guid]::NewGuid().ToString('N').Substring(0, 8)
        # Short transient paths: workspace path plus a deep entry path approaches the Windows MAX_PATH limit.
        $temporaryJar = Join-Path $VariantRoot "t-$token.jar"
        $staging = Join-Path $VariantRoot "s-$token"
        try {
            Copy-Item -LiteralPath $BaselineJar -Destination $temporaryJar
            $staged = Join-Path $staging $entry.Replace('/', [IO.Path]::DirectorySeparatorChar)
            New-Item -ItemType Directory -Path (Split-Path -Parent $staged) -Force | Out-Null
            Copy-Item -LiteralPath $template -Destination $staged
            & $JarTool --update --file $temporaryJar -C $staging $entry
            if ($LASTEXITCODE -ne 0) { throw "jar --update failed with exit code $LASTEXITCODE." }
            Test-VariantArchive $temporaryJar $entry $templateHash
            Move-Item -LiteralPath $temporaryJar -Destination $variant -Force
            @("baselineSha256=$BaselineHash", "templateSha256=$templateHash", "entry=$entry",
              "variantSha256=$(Get-FileSha256 $variant)") | Set-Content -LiteralPath $variantManifest -Encoding ascii
        } finally {
            if (Test-Path -LiteralPath $temporaryJar) { Remove-Item -LiteralPath $temporaryJar -Force }
            if (Test-Path -LiteralPath $staging) {
                $resolved = (Resolve-Path -LiteralPath $staging).Path
                if ($resolved.StartsWith((Resolve-Path -LiteralPath $VariantRoot).Path, [StringComparison]::OrdinalIgnoreCase)) {
                    Remove-Item -LiteralPath $resolved -Recurse -Force
                }
            }
        }
    }
    # The manifest is verified again immediately before use, whether the jar was cached or just built.
    $final = Read-KeyValueFile $variantManifest
    if ($final['baselineSha256'] -ne $BaselineHash -or $final['variantSha256'] -ne (Get-FileSha256 $variant)) {
        throw "Variant jar failed its baseline/hash manifest check for $Id."
    }
    return $variant
}

# ---- desired configuration -------------------------------------------------------------------------

function Resolve-Configuration([string]$Id) {
    $baselineHash = Get-PinnedBaselineHash
    if (-not $Id) { return @{ Jar = $BaselineJar; Rules = ''; BaselineHash = $baselineHash } }
    $template = Join-Path $FaultDirectory "$Id.html"
    $rules = Join-Path $FaultDirectory "$Id.proxy.properties"
    $hasTemplate = Test-Path -LiteralPath $template
    $hasRules = Test-Path -LiteralPath $rules
    if ($hasTemplate -eq $hasRules) { throw "Fault '$Id' must have exactly one of a template or a proxy rules file." }
    if ($hasTemplate) { return @{ Jar = (Get-VariantJar $Id $baselineHash); Rules = ''; BaselineHash = $baselineHash } }
    return @{ Jar = $BaselineJar; Rules = $rules; BaselineHash = $baselineHash }
}

# A fingerprint of the data-bearing pages. It detects state changed by an executed action (new owner, new
# visit, edited pet) so the application is restarted only when the seeded data is no longer intact.
function Get-SeedFingerprint {
    $parts = [Collections.Generic.List[string]]::new()
    foreach ($id in 1..10) {
        $result = Get-HttpResult "$DirectBaseUrl/owners/$id"
        $parts.Add("$id|$($result.Status)|$($result.Body -replace '\s+', ' ')")
    }
    foreach ($page in 1..3) {
        $result = Get-HttpResult "$DirectBaseUrl/owners?page=$page&lastName="
        $parts.Add("p$page|$($result.Status)|$($result.Body -replace '\s+', ' ')")
    }
    foreach ($id in 11..12) { $parts.Add("$id|$((Get-HttpResult "$DirectBaseUrl/owners/$id").Status)") }
    $sha = [Security.Cryptography.SHA256]::Create()
    try {
        return ([BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes(($parts -join "`n"))))).Replace('-', '').ToLowerInvariant()
    } finally { $sha.Dispose() }
}

function Test-AppRunsJar([string]$JarPath) {
    $owner = Get-PortOwner $AppPort
    if ($owner -eq 0) { return $false }
    return (Get-CommandLine $owner) -like "*$JarPath*"
}

function Restart-App([string]$JarPath) {
    Stop-App
    $state = Read-State
    $state.appPid = Start-App $JarPath
    $state.appJar = $JarPath
    $state.seedFingerprint = Get-SeedFingerprint
    Save-State $state
}

# Starts the application only when it is missing, runs another jar, or its seeded data was changed.
function Ensure-App([string]$JarPath) {
    $state = Read-State
    $owner = Get-PortOwner $AppPort
    $reusable = (Test-AppRunsJar $JarPath) -and $state.appPid -eq $owner -and $state.seedFingerprint -and `
        ((Get-SeedFingerprint) -eq $state.seedFingerprint)
    if ($reusable) { return }
    Restart-App $JarPath
}

function Ensure-Proxy([string]$RulesPath, [bool]$Restart) {
    $state = Read-State
    if (-not $RulesPath) {
        Stop-Proxy
        $state.proxyPid = 0
        $state.proxyRules = ''
        Save-State $state
        return
    }
    $owner = Get-PortOwner $ProxyPort
    if (-not $Restart -and $owner -ne 0 -and $state.proxyPid -eq $owner -and $state.proxyRules -eq $RulesPath) { return }
    Stop-Proxy
    $state.proxyPid = Start-Proxy $RulesPath
    $state.proxyRules = $RulesPath
    Save-State $state
}

function Write-Endpoints([bool]$ThroughProxy) {
    $browser = if ($ThroughProxy) { $ProxyBaseUrl } else { $DirectBaseUrl }
    Write-Output (@{ browserBaseUrl = $browser; directBaseUrl = $DirectBaseUrl } | ConvertTo-Json -Compress)
}

function Assert-CleanBaselineServed {
    $page = Get-HttpResult "$DirectBaseUrl/owners/find"
    if ($page.Status -ne 200 -or -not $page.Body.Contains($BaselineFindMarker)) {
        throw 'The running application does not serve the clean baseline markup.'
    }
}

switch ($Command) {
    'Activate' {
        if (-not $FaultId) { throw 'Activate requires -FaultId' }
        $configuration = Resolve-Configuration $FaultId
        Ensure-App $configuration.Jar
        Ensure-Proxy $configuration.Rules $false
        Write-Endpoints ([bool]$configuration.Rules)
    }
    'ResetState' {
        if (-not $FaultId) { throw 'ResetState requires -FaultId' }
        $configuration = Resolve-Configuration $FaultId
        Ensure-App $configuration.Jar
        Ensure-Proxy $configuration.Rules $true
        Write-Endpoints ([bool]$configuration.Rules)
    }
    'RestartApp' {
        if (-not $FaultId) { throw 'RestartApp requires -FaultId' }
        $configuration = Resolve-Configuration $FaultId
        Restart-App $configuration.Jar
        Write-Endpoints ([bool]$configuration.Rules)
    }
    'Baseline' {
        $configuration = Resolve-Configuration ''
        Ensure-App $configuration.Jar
        Ensure-Proxy '' $false
        Assert-CleanBaselineServed
        Write-Log "baseline jar verified (SHA-256 $($configuration.BaselineHash))"
        Write-Endpoints $false
    }
    'Stop' {
        Stop-Proxy
        Stop-App
        if (Test-Path -LiteralPath $StateFile) { Remove-Item -LiteralPath $StateFile -Force }
        Write-Log "stopped; ports $AppPort and $ProxyPort are free"
    }
}
