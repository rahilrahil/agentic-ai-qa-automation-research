<#
.SYNOPSIS
  Runs the pinned Maven under a machine-wide mutex so concurrent sessions never compile into the same
  target directory at the same time.
.EXAMPLE
  scripts\confirmatory\invoke-maven.ps1 -q test-compile
#>
param([Parameter(Mandatory, ValueFromRemainingArguments = $true)][string[]]$MavenArguments)
$ErrorActionPreference = 'Stop'
$FrameworkRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$env:JAVA_HOME = Join-Path $ResearchRoot 'runtime\jdk-21'
$Maven = Join-Path $ResearchRoot 'runtime\maven-3.9.16\bin\mvn.cmd'
$mutex = New-Object System.Threading.Mutex($false, 'Global\agentic-qa-maven')
try {
    [void]$mutex.WaitOne()
    & $Maven --file (Join-Path $FrameworkRoot 'pom.xml') @MavenArguments
    $code = $LASTEXITCODE
} finally {
    $mutex.ReleaseMutex()
    $mutex.Dispose()
}
exit $code
