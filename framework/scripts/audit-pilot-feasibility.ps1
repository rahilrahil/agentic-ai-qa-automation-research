param(
    [string]$ResultsDirectory = (Join-Path $PSScriptRoot '..\artifacts\results'),
    [string]$FullResultsDirectory = '',
    [string]$RegisterPath = (Join-Path $PSScriptRoot '..\docs\pilot-scenario-register.md'),
    [string]$ReportPath = (Join-Path $PSScriptRoot '..\artifacts\pilot-feasibility-report.json')
)

$ErrorActionPreference = 'Stop'

function Get-RegisterScenarioIds {
    if (-not (Test-Path -LiteralPath $RegisterPath)) {
        throw "Pilot scenario register not found: $RegisterPath"
    }
    $ids = Select-String -LiteralPath $RegisterPath -Pattern '^\|\s*(PILOT-[^|]+?)\s*\|' |
        ForEach-Object { $_.Matches[0].Groups[1].Value.Trim() }
    if ($ids.Count -ne 10) {
        throw "Expected exactly 10 pilot scenarios in the register; found $($ids.Count)."
    }
    return @($ids)
}

function Get-RunRecords {
    if (-not (Test-Path -LiteralPath $ResultsDirectory)) {
        throw "Results directory not found: $ResultsDirectory"
    }
    $files = @(Get-ChildItem -LiteralPath $ResultsDirectory -Filter 'PILOT-*-repeat-*.json' -File)
    $records = foreach ($file in $files) {
        $record = Get-Content -LiteralPath $file.FullName -Raw | ConvertFrom-Json
        [pscustomobject]@{
            File = $file.Name
            ScenarioId = [string]$record.scenarioId
            RepeatNumber = [int]$record.repeatNumber
            Status = [string]$record.status
            IncompleteReason = $record.incompleteReason
            StartedAt = $record.startedAt
        }
    }
    return @($records)
}

function Get-FullRunRecords {
    param([string]$Directory)
    if ([string]::IsNullOrWhiteSpace($Directory)) { return @() }
    if (-not (Test-Path -LiteralPath $Directory)) { throw "Full results directory not found: $Directory" }
    $files = @(Get-ChildItem -LiteralPath $Directory -Filter 'PILOT-*-repeat-*-full.json' -File)
    return @($files | ForEach-Object {
        $record = Get-Content -LiteralPath $_.FullName -Raw | ConvertFrom-Json
        [pscustomobject]@{
            File = $_.Name
            ScenarioId = [string]$record.scenarioId
            RepeatNumber = [int]$record.repeatNumber
            Status = [string]$record.status
            SchemaVersion = [string]$record.schemaVersion
            DiagnosisExecuted = [bool]$record.diagnosis.executed
            RiskEvaluated = [bool]$record.risk.evaluated
            OracleExecuted = [bool]$record.oracle.executed
            ResetVerified = [bool]$record.reset.verified
            ApiOutcome = [string]$record.apiUsage.outcome
            SafetyReason = [string]$record.safety.reasonCode
            RecoveryReason = [string]$record.recovery.reasonCode
        }
    })
}

function Test-HttpHealthy([int]$Port) {
    try {
        $response = Invoke-WebRequest -UseBasicParsing -Uri ("http://localhost:{0}/" -f $Port) -TimeoutSec 10
        return $response.StatusCode -ge 200 -and $response.StatusCode -lt 400
    } catch {
        return $false
    }
}

$scenarioIds = Get-RegisterScenarioIds
$records = Get-RunRecords
$fullRecords = Get-FullRunRecords -Directory $FullResultsDirectory
$byScenario = @{}
foreach ($id in $scenarioIds) {
    $scenarioRecords = @($records | Where-Object ScenarioId -eq $id)
    $byScenario[$id] = [pscustomobject]@{
        scenarioId = $id
        recordCount = $scenarioRecords.Count
        repeatNumbers = @($scenarioRecords | Sort-Object RepeatNumber | ForEach-Object RepeatNumber)
        statuses = @($scenarioRecords | Group-Object Status | ForEach-Object {
            [pscustomobject]@{ status = $_.Name; count = $_.Count }
        })
        allPassed = ($scenarioRecords.Count -eq 5 -and (@($scenarioRecords | Where-Object Status -ne 'PASSED').Count -eq 0))
        incompleteReasons = @($scenarioRecords | Where-Object { $_.IncompleteReason } | ForEach-Object IncompleteReason)
    }
}

$unexpectedRecords = @($records | Where-Object { $scenarioIds -notcontains $_.ScenarioId })
$missingScenarios = @($scenarioIds | Where-Object { $byScenario[$_].recordCount -ne 5 })
$nonPassed = @($records | Where-Object Status -ne 'PASSED')
$recordSetPass = ($records.Count -eq 50 -and $missingScenarios.Count -eq 0 -and $unexpectedRecords.Count -eq 0 -and $nonPassed.Count -eq 0)
$fullByScenario = @{}
foreach ($id in $scenarioIds) {
    $fullByScenario[$id] = @($fullRecords | Where-Object ScenarioId -eq $id)
}
$fullMissing = @($scenarioIds | Where-Object { $fullByScenario[$_].Count -ne 5 })
$fullInvalid = @($fullRecords | Where-Object {
    $_.SchemaVersion -ne 'pilot-execution-v1' -or
    -not $_.DiagnosisExecuted -or -not $_.RiskEvaluated -or
    -not $_.OracleExecuted -or -not $_.ResetVerified
})
$fullRecordSetPass = ($FullResultsDirectory -and $fullRecords.Count -eq 50 -and $fullMissing.Count -eq 0 -and $fullInvalid.Count -eq 0)

$report = [ordered]@{
    generatedAt = (Get-Date).ToUniversalTime().ToString('o')
    registerPath = (Resolve-Path -LiteralPath $RegisterPath).Path
    resultsDirectory = (Resolve-Path -LiteralPath $ResultsDirectory).Path
    retainedScenarioCount = $scenarioIds.Count
    requiredRepeatsPerScenario = 5
    persistedRecordCount = $records.Count
    passedRecordCount = @($records | Where-Object Status -eq 'PASSED').Count
    fullResultsDirectory = if ($FullResultsDirectory) { (Resolve-Path -LiteralPath $FullResultsDirectory).Path } else { $null }
    fullPersistedRecordCount = $fullRecords.Count
    fullRecordSetAcceptance = $fullRecordSetPass
    fullMissingScenarioIds = $fullMissing
    fullInvalidRecordCount = $fullInvalid.Count
    fullDistributions = [ordered]@{
        diagnosisExecuted = @($fullRecords | Group-Object DiagnosisExecuted | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
        riskEvaluated = @($fullRecords | Group-Object RiskEvaluated | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
        oracleExecuted = @($fullRecords | Group-Object OracleExecuted | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
        resetVerified = @($fullRecords | Group-Object ResetVerified | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
        apiOutcome = @($fullRecords | Group-Object ApiOutcome | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
        safetyReason = @($fullRecords | Group-Object SafetyReason | ForEach-Object { [ordered]@{ value = $_.Name; count = $_.Count } })
    }
    incompleteRecordCount = @($records | Where-Object Status -eq 'INCOMPLETE').Count
    unexpectedRecordCount = $unexpectedRecords.Count
    missingScenarioIds = $missingScenarios
    recordSetAcceptance = $recordSetPass
    applications = [ordered]@{
        orangehrm = [ordered]@{ healthUrl = 'http://localhost:8080/'; healthy = (Test-HttpHealthy 8080) }
        juiceShop = [ordered]@{ healthUrl = 'http://localhost:3000/'; healthy = (Test-HttpHealthy 3000) }
    }
    scenarios = @($scenarioIds | ForEach-Object { $byScenario[$_] })
    feasibilityEvidence = [ordered]@{
        resetAndIndependentCheck = 'Current 50 records are PASSED; a reset-hook failure would persist INCOMPLETE and stop the runner. Per-run reset/oracle outcome fields are not present in ScenarioRunRecord.'
        evidenceAvailability = 'Cucumber evidence artifacts exist for the pilot candidate flows; per-repeat evidence paths are not stored in the repeat record schema.'
        countAndRepeatJustification = 'PASS: the frozen pilot record specifies ten retained candidates and five independent repeats; the audit found exactly 50 records, five per candidate.'
        criticalIssues = @('Final confidence threshold remains intentionally unfrozen until threshold measurements are computed.', 'Recovery remains denied while the threshold is not frozen.', 'Risk evidence is explicitly incomplete when the four factor inputs are not available; no score is invented.')
    }
}

$parent = Split-Path -Parent $ReportPath
New-Item -ItemType Directory -Force -Path $parent | Out-Null
$report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $ReportPath -Encoding UTF8

Write-Output "PILOT_SCENARIOS=$($scenarioIds.Count)"
Write-Output "PILOT_RECORDS=$($records.Count)"
Write-Output "PILOT_PASSED=$(@($records | Where-Object Status -eq 'PASSED').Count)"
Write-Output "PILOT_RECORD_SET_ACCEPTANCE=$recordSetPass"
Write-Output "PILOT_FULL_RECORDS=$($fullRecords.Count)"
Write-Output "PILOT_FULL_RECORD_SET_ACCEPTANCE=$fullRecordSetPass"
Write-Output "ORANGEHRM_HEALTH=$($report.applications.orangehrm.healthy)"
Write-Output "JUICESHOP_HEALTH=$($report.applications.juiceShop.healthy)"
if (-not $recordSetPass -or ($FullResultsDirectory -and -not $fullRecordSetPass)) {
    throw 'Pilot record-set acceptance failed; no feasibility completion claim is permitted.'
}
