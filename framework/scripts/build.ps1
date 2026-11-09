$ErrorActionPreference = 'Stop'

$FrameworkRoot = Split-Path -Parent $PSScriptRoot
$ResearchRoot = Split-Path -Parent $FrameworkRoot
$env:JAVA_HOME = Join-Path $ResearchRoot 'runtime\jdk-21'
$Maven = Join-Path $ResearchRoot 'runtime\maven-3.9.16\bin\mvn.cmd'

# A private Java runtime keeps the research build independent from the machine-wide Java version.
& $Maven --file (Join-Path $FrameworkRoot 'pom.xml') clean package
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

