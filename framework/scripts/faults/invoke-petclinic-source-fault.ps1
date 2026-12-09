param(
    [Parameter(Mandatory)]
    [ValidateSet('Activate', 'Reset')]
    [string]$Mode,
    [Parameter(Mandatory)]
    [ValidateSet(
        'PETCLINIC-LOCATOR-OWNER-SEARCH-001',
        'PETCLINIC-TIMING-OWNER-SEARCH-001',
        'PETCLINIC-REGRESSION-OWNER-SEARCH-001',
        'PETCLINIC-REGRESSION-OWNER-SEARCH-002')]
    [string]$FaultId
)

$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ResearchRoot  = Split-Path -Parent $FrameworkRoot
$JarDir        = Join-Path $ResearchRoot 'applications\spring-petclinic'
$JarPath       = Join-Path $JarDir 'spring-petclinic.jar'
$LegacyBaselinePath = Join-Path $JarDir 'spring-petclinic-baseline.jar'
$VariantRoot   = Join-Path $JarDir 'fault-variants'
$BaselineHashFile = Join-Path $VariantRoot 'baseline.sha256'
$JarTool       = Join-Path $ResearchRoot 'runtime\jdk-21\bin\jar.exe'

$EntryPath = switch ($FaultId) {
    'PETCLINIC-LOCATOR-OWNER-SEARCH-001'    { 'BOOT-INF/classes/templates/owners/findOwners.html' }
    'PETCLINIC-TIMING-OWNER-SEARCH-001'     { 'BOOT-INF/classes/templates/owners/ownersList.html' }
    'PETCLINIC-REGRESSION-OWNER-SEARCH-001' { 'BOOT-INF/classes/templates/owners/ownersList.html' }
    'PETCLINIC-REGRESSION-OWNER-SEARCH-002' { 'BOOT-INF/classes/templates/owners/ownersList.html' }
}
$FaultTemplate = switch ($FaultId) {
    'PETCLINIC-LOCATOR-OWNER-SEARCH-001'    { Join-Path $FrameworkRoot 'faults\petclinic-findOwners-LOCATOR.html' }
    'PETCLINIC-TIMING-OWNER-SEARCH-001'     { Join-Path $FrameworkRoot 'faults\petclinic-ownersList-TIMING.html' }
    'PETCLINIC-REGRESSION-OWNER-SEARCH-001' { Join-Path $FrameworkRoot 'faults\petclinic-ownersList-REGRESSION-FRANKLIN.html' }
    'PETCLINIC-REGRESSION-OWNER-SEARCH-002' { Join-Path $FrameworkRoot 'faults\petclinic-ownersList-REGRESSION-DAVIS.html' }
}

if (-not (Test-Path -LiteralPath $JarPath)) {
    throw "PetClinic baseline JAR not found: $JarPath"
}

function Get-FileSha256([string]$Path) {
    $sha = [Security.Cryptography.SHA256]::Create()
    $stream = [IO.File]::OpenRead($Path)
    try {
        return ([BitConverter]::ToString($sha.ComputeHash($stream))).Replace('-', '').ToLowerInvariant()
    } finally {
        $stream.Dispose()
        $sha.Dispose()
    }
}

function Get-BaselineHash {
    return Get-FileSha256 $JarPath
}

function Assert-BaselineIsPinned([string]$CurrentHash) {
    if (Test-Path -LiteralPath $BaselineHashFile) {
        $recordedHash = (Get-Content -LiteralPath $BaselineHashFile -Raw).Trim().ToLowerInvariant()
        if ($recordedHash -ne $CurrentHash) {
            throw "PetClinic baseline JAR changed after variant preparation. Expected SHA-256 $recordedHash; found $CurrentHash. Rebuild the approved fault variants from the new baseline before running pilots."
        }
        return
    }

    New-Item -ItemType Directory -Path $VariantRoot -Force | Out-Null
    Set-Content -LiteralPath $BaselineHashFile -Value $CurrentHash -Encoding ascii
}

function Test-ZipReadable([string]$ArchivePath, [string]$ExpectedEntry, [string]$ExpectedEntryHash) {
    Add-Type -Assembly 'System.IO.Compression.FileSystem'
    $archive = [System.IO.Compression.ZipFile]::OpenRead($ArchivePath)
    try {
        $names = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
        $targetEntries = @()
        foreach ($entry in $archive.Entries) {
            if (-not $names.Add($entry.FullName)) {
                throw "Duplicate ZIP entry found in PetClinic variant: $($entry.FullName)"
            }
            if ($entry.FullName -eq $ExpectedEntry) { $targetEntries += $entry }

            # Read every entry to EOF so decompression and ZIP CRC/size errors are
            # discovered before this immutable artifact can be used by a pilot.
            $entryStream = $entry.Open()
            try {
                $buffer = [byte[]]::new(65536)
                while ($entryStream.Read($buffer, 0, $buffer.Length) -gt 0) { }
            } finally {
                $entryStream.Dispose()
            }
        }
        if ($targetEntries.Count -ne 1) {
            throw "Expected exactly one '$ExpectedEntry' entry in PetClinic variant; found $($targetEntries.Count)."
        }
        $targetStream = $targetEntries[0].Open()
        try {
            $sha = [Security.Cryptography.SHA256]::Create()
            try {
                $actualHash = ([BitConverter]::ToString($sha.ComputeHash($targetStream))).Replace('-', '').ToLowerInvariant()
            } finally {
                $sha.Dispose()
            }
        } finally {
            $targetStream.Dispose()
        }
        if ($actualHash -ne $ExpectedEntryHash) {
            throw "PetClinic variant template content does not match the approved template for $ExpectedEntry."
        }
    } finally {
        $archive.Dispose()
    }
}

if ($Mode -eq 'Reset') {
    # Older injector versions temporarily replaced spring-petclinic.jar. If an
    # interrupted legacy run left that backup, restore it before continuing.
    if (Test-Path -LiteralPath $LegacyBaselinePath) {
        Copy-Item -LiteralPath $LegacyBaselinePath -Destination $JarPath -Force
        Remove-Item -LiteralPath $LegacyBaselinePath -Force
        Write-Output 'Restored the legacy PetClinic baseline JAR.'
    }
    $currentHash = Get-BaselineHash
    if (Test-Path -LiteralPath $BaselineHashFile) {
        Assert-BaselineIsPinned $currentHash
    }
    Write-Output 'PetClinic baseline JAR remains unchanged; pilot used an isolated fault-variant JAR.'
    exit 0
}

if (-not (Test-Path -LiteralPath $FaultTemplate)) {
    throw "Fault template not found: $FaultTemplate"
}
if (-not (Test-Path -LiteralPath $JarTool)) {
    throw "Pinned JDK 21 jar tool not found: $JarTool"
}
if (Get-NetTCPConnection -LocalPort 8090 -State Listen -ErrorAction SilentlyContinue) {
    throw 'PetClinic must be stopped before preparing or activating a fault variant.'
}

$baselineHash = Get-BaselineHash
Assert-BaselineIsPinned $baselineHash
$variantDirectory = Join-Path (Join-Path $VariantRoot $baselineHash) ''
$variantPath = Join-Path $variantDirectory "$FaultId.jar"
$variantManifestPath = "$variantPath.manifest"
$templateHash = Get-FileSha256 $FaultTemplate

# Variant JARs are built once from the pinned baseline and then treated as
# immutable. Repeated matrix runs only select the cached artifact; they never
# rewrite a compressed JAR entry or mutate the clean baseline.
$cacheValid = $false
if ((Test-Path -LiteralPath $variantPath) -and (Test-Path -LiteralPath $variantManifestPath)) {
    $cacheManifest = @{}
    foreach ($line in Get-Content -LiteralPath $variantManifestPath) {
        $parts = $line -split '=', 2
        if ($parts.Count -eq 2) { $cacheManifest[$parts[0]] = $parts[1] }
    }
    $actualVariantHash = Get-FileSha256 $variantPath
    $cacheValid = $cacheManifest['baselineSha256'] -eq $baselineHash -and
        $cacheManifest['templateSha256'] -eq $templateHash -and
        $cacheManifest['variantSha256'] -eq $actualVariantHash
}

if (-not $cacheValid) {
    New-Item -ItemType Directory -Path $variantDirectory -Force | Out-Null
    $token = [guid]::NewGuid().ToString('N')
    # Keep transient paths short: the app workspace path plus a deep ZIP entry
    # path can exceed Windows PowerShell's traditional MAX_PATH limit.
    $temporaryJar = Join-Path $VariantRoot "t-$token.jar"
    $stagingRoot = Join-Path $VariantRoot "s-$token"
    try {
        Copy-Item -LiteralPath $JarPath -Destination $temporaryJar
        $stagedTemplate = Join-Path $stagingRoot ($EntryPath.Replace('/', [IO.Path]::DirectorySeparatorChar))
        New-Item -ItemType Directory -Path (Split-Path -Parent $stagedTemplate) -Force | Out-Null
        Copy-Item -LiteralPath $FaultTemplate -Destination $stagedTemplate

        # The pinned JDK jar tool updates the archive and maintains ZIP entry
        # metadata. It is used only to prepare each fault artifact once.
        & $JarTool --update --file $temporaryJar -C $stagingRoot $EntryPath
        if ($LASTEXITCODE -ne 0) { throw "JDK jar --update failed with exit code $LASTEXITCODE." }
        # JDK jar --validate emits false class-name mismatch warnings for this
        # Spring Boot layout because application classes live under BOOT-INF/classes.
        # Instead, Test-ZipReadable decompresses every entry and checks the exact
        # patched resource; the pilot startup is the format-compatibility smoke gate.
        Test-ZipReadable $temporaryJar $EntryPath $templateHash
        Move-Item -LiteralPath $temporaryJar -Destination $variantPath -Force
        $variantHash = Get-FileSha256 $variantPath
        @(
            "baselineSha256=$baselineHash"
            "templateSha256=$templateHash"
            "variantSha256=$variantHash"
        ) | Set-Content -LiteralPath $variantManifestPath -Encoding ascii
        $cacheValid = $true
    } finally {
        if (Test-Path -LiteralPath $temporaryJar) {
            Remove-Item -LiteralPath $temporaryJar -Force
        }
        if (Test-Path -LiteralPath $stagingRoot) {
            $resolvedStaging = (Resolve-Path -LiteralPath $stagingRoot).Path
            $resolvedVariantRoot = (Resolve-Path -LiteralPath $VariantRoot).Path.TrimEnd([IO.Path]::DirectorySeparatorChar) + [IO.Path]::DirectorySeparatorChar
            if ($resolvedStaging.StartsWith($resolvedVariantRoot, [StringComparison]::OrdinalIgnoreCase)) {
                Remove-Item -LiteralPath $resolvedStaging -Recurse -Force
            } else {
                throw "Refusing to remove staging path outside variant directory: $resolvedStaging"
            }
        }
    }
}

if (-not $cacheValid) { throw "PetClinic fault variant was not prepared and verified: $FaultId" }
Write-Output "$FaultId prepared and verified as an immutable JAR variant; baseline SHA-256 $baselineHash. Start the variant using start-faulted-research-app.ps1."
