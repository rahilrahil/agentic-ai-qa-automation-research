<#
.SYNOPSIS
  Runs one confirmatory-study command through Maven (profile confirmatory-study).
.EXAMPLE
  scripts\confirmatory\run-study.ps1 -Command AUDIT -Scenarios JS-LOC-1,JS-LOC-2 -Output artifacts/results/audit-js
  scripts\confirmatory\run-study.ps1 -Command RUN -Split CONFIRMATORY -Repeats 10 -Output artifacts/results/confirmatory-20261212
#>
param(
    [Parameter(Mandatory)][ValidateSet('PREFLIGHT', 'AUDIT', 'LOCK', 'RUN', 'FIDELITY', 'ANALYZE')][string]$Command,
    [string[]]$Scenarios = @(),
    [ValidateSet('DEVELOPMENT', 'CONFIRMATORY')][string]$Split = 'CONFIRMATORY',
    [string]$Output = 'artifacts/results/confirmatory-scratch',
    [int]$Repeats = 1,
    [long]$Seed = 20261212,
    [string]$Phase = 'CONFIRMATORY',
    [long]$MaxInputTokens = 20000000,
    [int]$DomMaxChars = 60000,
    [string]$Manifest = '',
    [int]$FrozenThreshold = 70
)
$ErrorActionPreference = 'Stop'
# The study runs on the frozen Chrome for Testing build recorded in environment.properties, never on the
# auto-updating system Chrome, so a browser update cannot change results between runs.
if (-not $env:RESEARCH_CHROME_BINARY) {
    $pinned = Join-Path $PSScriptRoot '..\..\..\runtime\chrome-for-testing\158.0.8127.108\chrome-win64\chrome.exe'
    if (Test-Path $pinned) { $env:RESEARCH_CHROME_BINARY = (Resolve-Path $pinned).Path }
}
# On this Windows host the JDK cannot open an NIO selector with the default temp directory (AF_UNIX loopback),
# which breaks the test JVM, the HTTP oracle channel and the fault proxies. A short existing directory fixes it.
$logs = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\logs')).Path
if (-not $env:MAVEN_ARGS) { $env:MAVEN_ARGS = "-DargLine=-Djdk.net.unixdomain.tmpdir=$logs" }
$args2 = @('verify', '-Pconfirmatory-study', '-Dit.test=ConfirmatoryStudyIT', '-DfailIfNoTests=false', '-Dtest=NONE', '-Dsurefire.failIfNoSpecifiedTests=false',
    "-Dstudy.command=$Command", "-Dstudy.split=$Split", "-Dstudy.output=$Output", "-Dstudy.repeats=$Repeats",
    "-Dstudy.seed=$Seed", "-Dstudy.phase=$Phase", "-Dstudy.maxInputTokens=$MaxInputTokens", "-Dstudy.domMaxChars=$DomMaxChars")
$args2 += "-Dstudy.frozenThreshold=$FrozenThreshold"
if ($Manifest) { $args2 += "-Dstudy.manifest=$Manifest" }
if ($Scenarios.Count -gt 0) { $args2 += "-Dstudy.scenarios=$($Scenarios -join ',')" }
& (Join-Path $PSScriptRoot 'invoke-maven.ps1') @args2
exit $LASTEXITCODE
