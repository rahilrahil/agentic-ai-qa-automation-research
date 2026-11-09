$ErrorActionPreference = 'Stop'

$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$env:JAVA_HOME = Join-Path $ResearchRoot 'runtime\jdk-21'
$Maven = Join-Path $ResearchRoot 'runtime\maven-3.9.16\bin\mvn.cmd'

& $Maven --file (Join-Path $FrameworkRoot 'pom.xml') clean test
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

