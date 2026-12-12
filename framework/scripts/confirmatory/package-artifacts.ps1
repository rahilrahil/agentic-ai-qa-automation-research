param(
    [Parameter(Mandatory = $true)][string]$StudyDirectory,
    [Parameter(Mandatory = $true)][string]$Destination,
    [string]$Manifest = 'artifacts/confirmatory/study-manifest.json'
)
# Builds a self-contained reproducibility package from a finished study. It copies; it never publishes,
# uploads or pushes. API keys are never copied: config/ai.properties is excluded by construction, and the
# package is scanned for key-shaped strings before the checksum file is written.
$ErrorActionPreference = 'Stop'
$framework = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$study = (Resolve-Path (Join-Path $framework $StudyDirectory)).Path
$target = Join-Path $framework $Destination
if (Test-Path $target) { throw "Destination already exists: $target" }
New-Item -ItemType Directory -Force $target | Out-Null

function Copy-Tree($relative) {
    $source = Join-Path $framework $relative
    if (-not (Test-Path $source)) { return }
    $dest = Join-Path $target $relative
    New-Item -ItemType Directory -Force (Split-Path $dest) | Out-Null
    Copy-Item $source $dest -Recurse -Force
}

# Raw per-run records, evidence and analysis outputs.
Copy-Item $study (Join-Path $target 'study-output') -Recurse -Force
# Locked inputs: lock manifest, harness source, scenarios, oracles, callbacks, prompts, fault patches, scripts, docs.
foreach ($path in @('src/main/java/com/raheel/agenticqa/confirmatory', 'src/main/java/com/raheel/agenticqa/applications',
        'src/test/java/com/raheel/agenticqa/confirmatory', 'faults/confirmatory', 'scripts/confirmatory', 'tools', 'pom.xml',
        'docs/confirmatory-study-plan.md', 'docs/confirmatory-scenarios-juice.md', 'docs/confirmatory-scenarios-petclinic.md',
        'docs/malhotra-benchmark-feasibility.md', 'docs/research-decision-register.md')) {
    Copy-Tree $path
}
Copy-Item (Join-Path $framework $Manifest) $target -Force
Copy-Item "$((Join-Path $framework $Manifest)).sha256" $target -Force -ErrorAction SilentlyContinue

# Secret scan: fail the packaging rather than ship a credential.
$pattern = 'sk-[A-Za-z0-9_\-]{20,}|apiKey\s*=\s*\S{12,}'
$hits = Get-ChildItem $target -Recurse -File | Select-String -Pattern $pattern -List
if ($hits) { throw "Possible secret found in: $($hits.Path -join ', ')" }

$sums = Get-ChildItem $target -Recurse -File | Where-Object { $_.Name -ne 'SHA256SUMS.txt' } | Sort-Object FullName | ForEach-Object {
    $relative = $_.FullName.Substring($target.Length + 1).Replace('\', '/')
    "$((Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower())  $relative"
}
Set-Content (Join-Path $target 'SHA256SUMS.txt') $sums -Encoding utf8
Write-Output "PACKAGE_READY $target files=$($sums.Count)"
